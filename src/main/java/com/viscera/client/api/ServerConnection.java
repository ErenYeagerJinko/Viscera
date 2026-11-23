package com.viscera.client.api;

import com.viscera.api.server.ApiServer;
import com.viscera.api.server.LocalServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Starts the local game server when the app launches and hands out the
 * shared {@link ApiClient}. If the server can't start, the reason is kept so
 * the screens can say what went wrong.
 */
public final class ServerConnection {

    private static final Logger LOG = LoggerFactory.getLogger(ServerConnection.class);
    private static volatile ApiServer server;
    private static volatile ApiClient client;
    private static volatile String problem = "The game server is still starting.";
    private static volatile CompletableFuture<ApiClient> ready = new CompletableFuture<>();

    private ServerConnection() {
    }

    /**
     * Starts the server in the background. Safe to call once at start-up.
     *
     * @param callbackExecutor where API results are delivered, for example {@code Platform::runLater}
     */
    public static synchronized void startInBackground(Executor callbackExecutor) {
        if (server != null || client != null) {
            return;
        }
        Thread starter = new Thread(() -> {
            try {
                ApiServer started = LocalServer.start();
                server = started;
                ApiClient api = new ApiClient("http://" + ApiServer.HOST + ":" + started.port()
                        + ApiServer.CONTEXT_PATH, callbackExecutor);
                client = api;
                problem = null;
                ready.complete(api);
                LOG.info("Game server ready on port {}", started.port());
            } catch (RuntimeException e) {
                problem = "The game server didn't start.";
                LOG.error("Game server failed to start", e);
                ready.completeExceptionally(e);
            }
        }, "game-server-start");
        starter.setDaemon(true);
        starter.start();
    }

    /**
     * The client once the server is up.
     *
     * @return completes with the client, or fails if the server didn't start
     */
    public static CompletableFuture<ApiClient> whenReady() {
        return ready;
    }

    /**
     * The client, if the server is already up.
     *
     * @return the client, or empty
     */
    public static Optional<ApiClient> client() {
        return Optional.ofNullable(client);
    }

    /**
     * Why there is no server, for showing to the player.
     *
     * @return the reason, or {@code null} when the server is up
     */
    public static String problem() {
        return problem;
    }

    /**
     * Stops the server, for example when the window closes.
     */
    public static synchronized void stop() {
        ApiServer running = server;
        server = null;
        client = null;
        problem = "The game server has stopped.";
        ready = new CompletableFuture<>();
        if (running != null) {
            running.stop();
        }
    }
}
