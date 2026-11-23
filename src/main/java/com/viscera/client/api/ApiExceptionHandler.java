package com.viscera.client.api;

import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;

/**
 * Turns failures into short messages that can be shown to the player.
 * Never shows exception names or stack traces.
 */
public final class ApiExceptionHandler {

    /** Shown when the server can't be reached. */
    public static final String NO_SERVER = "Can't reach the game server.";
    /** Shown for server errors and anything unexpected. */
    public static final String UNEXPECTED = "Something went wrong on the server.";

    private ApiExceptionHandler() {
    }

    /**
     * Picks a friendly message for a failure. For 4xx errors the server's own
     * message is used, since the server writes those for players.
     *
     * @param error the failure, possibly wrapped
     * @return a message for the player
     */
    public static String friendlyMessage(Throwable error) {
        Throwable cause = unwrap(error);
        if (!(cause instanceof ApiException api)) {
            return UNEXPECTED;
        }
        if (api.statusCode() == ApiException.NO_RESPONSE) {
            return NO_SERVER;
        }
        if (api.statusCode() >= 500) {
            return UNEXPECTED;
        }
        String message = api.getMessage();
        return message == null || message.isBlank() ? "That action isn't allowed right now." : message;
    }

    /**
     * Removes {@link CompletionException} and {@link ExecutionException} wrappers.
     *
     * @param error the failure
     * @return the real cause
     */
    public static Throwable unwrap(Throwable error) {
        Throwable current = error;
        while ((current instanceof CompletionException || current instanceof ExecutionException)
                && current.getCause() != null) {
            current = current.getCause();
        }
        return current;
    }
}
