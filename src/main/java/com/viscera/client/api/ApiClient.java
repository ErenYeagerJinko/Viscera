package com.viscera.client.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.viscera.api.dto.AdminLoginRequest;
import com.viscera.api.dto.AdminTokenDto;
import com.viscera.api.dto.CommandRequest;
import com.viscera.api.dto.ContentUpdateDto;
import com.viscera.api.dto.CreateProfileRequest;
import com.viscera.api.dto.CreateRunRequest;
import com.viscera.api.dto.ErrorResponse;
import com.viscera.api.dto.LeaderboardEntryDto;
import com.viscera.api.dto.ProfileDto;
import com.viscera.api.dto.RunResponse;
import com.viscera.api.server.ApiServer;
import com.viscera.api.server.RestRoutes;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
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
    private volatile String adminToken;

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

    /**
     * Takes the relic chosen after a floor; it lasts for the rest of the run.
     *
     * @param runId     run id
     * @param relicType the relic, for example {@code IRON_PLATING}
     * @return the run's view after taking it
     */
    public CompletableFuture<RunResponse> chooseRelic(String runId, String relicType) {
        return send("POST", RestRoutes.path(RestRoutes.RUN_RELIC, runId) + "?type="
                + java.net.URLEncoder.encode(relicType, java.nio.charset.StandardCharsets.UTF_8), null, RunResponse.class);
    }

    /**
     * Saves a run in its profile's save slot and closes it (save and quit).
     *
     * @param runId run id
     * @return completes when saved
     */
    public CompletableFuture<Void> saveRun(String runId) {
        return send("POST", RestRoutes.path(RestRoutes.RUN_SAVE, runId), null, Void.class);
    }

    /**
     * Saves a checkpoint of the active run without closing it.
     *
     * @param runId run id
     * @return completes when saved
     */
    public CompletableFuture<Void> saveCheckpoint(String runId) {
        return send("POST", RestRoutes.path(RestRoutes.RUN_SAVE, runId) + "?keepOpen=true", null, Void.class);
    }

    /**
     * Resumes a profile's saved run; the server gives it a new run id.
     *
     * @param playerId profile id
     * @return the view of the resumed run
     */
    public CompletableFuture<RunResponse> resumeRun(String playerId) {
        return send("POST", RestRoutes.path(RestRoutes.PROFILE_RESUME, playerId), null, RunResponse.class);
    }

    /**
     * Lists all profiles.
     *
     * @return the profiles
     */
    public CompletableFuture<List<ProfileDto>> listProfiles() {
        return send("GET", RestRoutes.PROFILES, null, new TypeReference<List<ProfileDto>>() { });
    }

    /**
     * Creates a profile.
     *
     * @param username profile name
     * @return the new profile
     */
    public CompletableFuture<ProfileDto> createProfile(String username) {
        return send("POST", RestRoutes.PROFILES, new CreateProfileRequest(username), ProfileDto.class);
    }

    /**
     * Deletes a profile.
     *
     * @param playerId profile id
     * @return completes when deleted
     */
    public CompletableFuture<Void> deleteProfile(String playerId) {
        return send("DELETE", RestRoutes.path(RestRoutes.PROFILE, playerId), null, Void.class);
    }

    /**
     * Gets a profile's finished runs.
     *
     * @param playerId profile id
     * @return the runs
     */
    public CompletableFuture<List<LeaderboardEntryDto>> history(String playerId) {
        return send("GET", RestRoutes.path(RestRoutes.PROFILE_HISTORY, playerId), null,
                new TypeReference<List<LeaderboardEntryDto>>() { });
    }

    /**
     * Gets the top runs.
     *
     * @param limit how many runs
     * @return the runs, best first
     */
    public CompletableFuture<List<LeaderboardEntryDto>> leaderboard(int limit) {
        return send("GET", RestRoutes.LEADERBOARD + "?limit=" + limit, null,
                new TypeReference<List<LeaderboardEntryDto>>() { });
    }

    /**
     * Gets the per-host statistics.
     *
     * @return host name to statistic
     */
    public CompletableFuture<Map<String, Object>> hostStats() {
        return send("GET", RestRoutes.HOST_STATS, null, new TypeReference<Map<String, Object>>() { });
    }

    /**
     * Logs in as admin. On success the token is kept and sent with every admin request.
     *
     * @param username admin user name
     * @param password admin password
     * @return the token details
     */
    public CompletableFuture<AdminTokenDto> adminLogin(String username, String password) {
        return send("POST", RestRoutes.ADMIN_LOGIN, new AdminLoginRequest(username, password), AdminTokenDto.class)
                .thenApply(token -> {
                    adminToken = token.getToken();
                    return token;
                });
    }

    /**
     * Logs out of the admin session on the server and forgets the token.
     *
     * @return completes when logged out
     */
    public CompletableFuture<Void> adminLogout() {
        CompletableFuture<Void> done = send("POST", RestRoutes.ADMIN_LOGOUT, null, Void.class);
        adminToken = null;
        return done;
    }

    /**
     * Gets the editable content values.
     *
     * @return one entry per host, enemy or relic
     */
    public CompletableFuture<List<ContentUpdateDto>> getContent() {
        return send("GET", RestRoutes.ADMIN_CONTENT, null, new TypeReference<List<ContentUpdateDto>>() { });
    }

    /**
     * Changes one content entry.
     *
     * @param update the new values, matched by name
     * @return all content after the change
     */
    public CompletableFuture<List<ContentUpdateDto>> updateContent(ContentUpdateDto update) {
        return send("PUT", RestRoutes.ADMIN_CONTENT, update, new TypeReference<List<ContentUpdateDto>>() { });
    }

    /**
     * Deletes a profile as admin.
     *
     * @param playerId profile id
     * @return completes when deleted
     */
    public CompletableFuture<Void> adminDeleteProfile(String playerId) {
        return send("DELETE", RestRoutes.path(RestRoutes.ADMIN_PROFILE, playerId), null, Void.class);
    }

    /**
     * Removes an invalid run from the records as admin.
     *
     * @param runId run id
     * @return completes when removed
     */
    public CompletableFuture<Void> adminDeleteRun(String runId) {
        return send("DELETE", RestRoutes.path(RestRoutes.ADMIN_RUN, runId), null, Void.class);
    }

    private <T> CompletableFuture<T> send(String method, String path, Object body, Class<T> type) {
        return send(method, path, body, mapper.getTypeFactory().constructType(type));
    }

    private <T> CompletableFuture<T> send(String method, String path, Object body, TypeReference<T> type) {
        return send(method, path, body, mapper.getTypeFactory().constructType(type));
    }

    private <T> CompletableFuture<T> send(String method, String path, Object body, JavaType type) {
        HttpRequest request;
        try {
            HttpRequest.BodyPublisher publisher = body == null ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body));
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    .timeout(REQUEST_TIMEOUT).header("Accept", JSON).method(method, publisher);
            if (body != null) {
                builder.header("Content-Type", JSON);
            }
            String token = adminToken;
            if (token != null && path.startsWith("/admin/")) {
                builder.header(RestRoutes.AUTH_HEADER, RestRoutes.BEARER_PREFIX + token);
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
                    return this.<T>read(response, type);
                })
                .whenCompleteAsync((value, error) -> { }, callbackExecutor);
    }

    private <T> T read(HttpResponse<String> response, JavaType type) {
        int status = response.statusCode();
        String text = response.body();
        if (status >= 200 && status < 300) {
            if (type.getRawClass() == Void.class || text == null || text.isBlank()) {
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
