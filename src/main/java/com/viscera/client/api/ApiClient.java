package com.viscera.client.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.viscera.api.dto.CommandRequest;
import com.viscera.api.dto.CreateRunRequest;
import com.viscera.api.dto.ErrorResponse;
import com.viscera.api.dto.RunResponse;
import com.viscera.api.server.ApiServer;
import com.viscera.api.server.RestRoutes;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;

/**
 * Talks to the game server over HTTP/JSON. This is the only way the client
 * reaches the server (GDD NFR-04).
 *
 * <p>Every call is asynchronous and never blocks. Results are delivered on
 * the executor given to the constructor; the app passes
 * {@code Platform::runLater} so results arrive on the JavaFX thread.
 * Failures complete the future with an {@link ApiException}.</p>
 */
public class ApiClient {

    /** How long one request may take before it fails. */
    public static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);

    private static final String JSON = "application/json";

    private final HttpClient http;
    private final ObjectMapper mapper = ApiServer.createObjectMapper();
    private final String baseUrl;
    private final Executor callbackExecutor;

    /**
     * Creates a client for a server.
     *
     * @param baseUrl          base URL including {@code /api}, for example {@code http://127.0.0.1:7070/api}
     * @param callbackExecutor where results are delivered, for example {@code Platform::runLater}
     */
    public ApiClient(String baseUrl, Executor callbackExecutor) {
        this.http = HttpClient.newBuilder().connectTimeout(REQUEST_TIMEOUT).build();
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.callbackExecutor = Objects.requireNonNull(callbackExecutor);
    }

    /**
     * Checks that the server is up.
     *
     * @return completes normally when {@code /health} answers
     */
    public CompletableFuture<Void> health() {
        return send("GET", RestRoutes.HEALTH, null, Void.class);
    }

    /**
     * Starts a new run.
     *
     * @param request seed, player and starting host
     * @return the first view of the run
     */
    public CompletableFuture<RunResponse> startRun(CreateRunRequest request) {
        return send("POST", RestRoutes.RUNS, request, RunResponse.class);
    }

    /**
     * Sends one command to a run.
     *
     * @param runId   run id
     * @param command the command
     * @return the view after the command
     */
    public CompletableFuture<RunResponse> sendCommand(String runId, CommandRequest command) {
        return send("POST", RestRoutes.path(RestRoutes.RUN_COMMAND, runId), command, RunResponse.class);
    }

    /**
     * Gets the current view of a run without changing it.
     *
     * @param runId run id
     * @return the view
     */
    public CompletableFuture<RunResponse> getState(String runId) {
        return send("GET", RestRoutes.path(RestRoutes.RUN_STATE, runId), null, RunResponse.class);
    }

    /**
     * Ends a run so the server records it.
     *
     * @param runId     run id
     * @param completed true if the run was won
     * @return completes when recorded
     */
    public CompletableFuture<Void> endRun(String runId, boolean completed) {
        return send("POST", RestRoutes.path(RestRoutes.RUN_END, runId) + "?completed=" + completed, null, Void.class);
    }

    private <T> CompletableFuture<T> send(String method, String path, Object body, Class<T> type) {
        HttpRequest request;
        try {
            HttpRequest.BodyPublisher publisher = body == null ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body));
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    .timeout(REQUEST_TIMEOUT).header("Accept", JSON).method(method, publisher);
            if (body != null) {
                builder.header("Content-Type", JSON);
            }
            request = builder.build();
        } catch (JsonProcessingException e) {
            return CompletableFuture.failedFuture(new ApiException(ApiException.NO_RESPONSE,
                    "Could not write the request.", e));
        }
        return http.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .handle((response, error) -> {
                    if (error != null) {
                        Throwable cause = error instanceof CompletionException && error.getCause() != null
                                ? error.getCause() : error;
                        throw new ApiException(ApiException.NO_RESPONSE, "The game server didn't answer.", cause);
                    }
                    return read(response, type);
                })
                .whenCompleteAsync((value, error) -> { }, callbackExecutor);
    }

    private <T> T read(HttpResponse<String> response, Class<T> type) {
        int status = response.statusCode();
        String text = response.body();
        if (status >= 200 && status < 300) {
            if (type == Void.class || text == null || text.isBlank()) {
                return null;
            }
            try {
                return mapper.readValue(text, type);
            } catch (JsonProcessingException e) {
                throw new ApiException(status, "The server sent something unexpected.", e);
            }
        }
        String message = null;
        try {
            message = text == null || text.isBlank() ? null : mapper.readValue(text, ErrorResponse.class).getMessage();
        } catch (JsonProcessingException e) {
            // not one of our error bodies
        }
        throw new ApiException(status, message, null);
    }
}
