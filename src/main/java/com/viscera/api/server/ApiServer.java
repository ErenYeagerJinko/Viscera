package com.viscera.api.server;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.viscera.api.dto.ErrorResponse;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.HttpResponseException;
import io.javalin.http.HttpStatus;
import io.javalin.json.JavalinJackson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;

/**
 * The local REST server the JavaFX client talks to.
 *
 * <p>All routes live under {@code /api}, use JSON, and listen on
 * {@code 127.0.0.1} only. Exceptions thrown by routes are turned into
 * {@link ErrorResponse} bodies by {@link ErrorMapper}.</p>
 */
public final class ApiServer {

    /** Prefix of every route. */
    public static final String CONTEXT_PATH = "/api";

    /** Port used when the caller doesn't pick one. */
    public static final int DEFAULT_PORT = 7070;

    /** Address the server binds to, so it is never reachable from other machines. */
    public static final String HOST = "127.0.0.1";

    private static final Logger LOG = LoggerFactory.getLogger(ApiServer.class);

    private final Javalin app;

    /**
     * Creates a server with the given route groups. Call {@link #start(int)} to run it.
     *
     * @param routeGroups the routes to serve besides {@code /health}
     */
    public ApiServer(List<RouteGroup> routeGroups) {
        this(createObjectMapper(), routeGroups);
    }

    /**
     * Creates a server with a custom JSON mapper.
     *
     * @param objectMapper mapper used for request and response bodies
     * @param routeGroups  the routes to serve besides {@code /health}
     */
    public ApiServer(ObjectMapper objectMapper, List<RouteGroup> routeGroups) {
        this.app = Javalin.create(config -> {
            config.showJavalinBanner = false;
            config.router.contextPath = CONTEXT_PATH;
            config.jsonMapper(new JavalinJackson(objectMapper, false));
        });

        app.get("/health", ctx -> ctx.json(Map.of("status", "UP")));
        app.exception(Exception.class, (error, ctx) -> handleError(error, ctx));
        // Javalin handles its own HttpResponseException types unless a handler is registered for them
        app.exception(HttpResponseException.class, (error, ctx) -> handleError(error, ctx));
        // Unknown URLs get Javalin's plain text 404; swap it for our JSON body.
        // 404s thrown by our own routes are already JSON and are left alone.
        app.error(HttpStatus.NOT_FOUND, ctx -> {
            String type = ctx.res().getContentType();
            if (type == null || !type.startsWith("application/json")) {
                ctx.json(ErrorResponse.of(HttpStatus.NOT_FOUND.getCode(), "Not found."));
            }
        });

        for (RouteGroup group : routeGroups) {
            group.register(app);
        }
    }

    /**
     * Creates the JSON mapper shared by all routes. Unknown fields are ignored
     * so small contract additions don't break older clients.
     *
     * @return a configured mapper
     */
    public static ObjectMapper createObjectMapper() {
        return new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    /**
     * Starts listening on {@code 127.0.0.1}.
     *
     * @param port the port, or 0 to let the system pick a free one
     * @return the port actually in use
     */
    public int start(int port) {
        app.start(HOST, port);
        LOG.info("API server listening on http://{}:{}{}", HOST, app.port(), CONTEXT_PATH);
        return app.port();
    }

    /**
     * Gets the port the server is listening on.
     *
     * @return the port, only valid after {@link #start(int)}
     */
    public int port() {
        return app.port();
    }

    /**
     * Stops the server and releases the port.
     */
    public void stop() {
        app.stop();
    }

    private static void handleError(Exception error, Context ctx) {
        ErrorResponse body = ErrorMapper.toResponse(error);
        if (body.getStatusCode() >= HttpStatus.INTERNAL_SERVER_ERROR.getCode()) {
            LOG.error("Unhandled error on {} {}", ctx.method(), ctx.path(), error);
        }
        ctx.status(body.getStatusCode()).json(body);
    }
}
