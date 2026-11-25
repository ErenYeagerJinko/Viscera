package com.viscera.client.api;

/**
 * A request to the game server failed, either with an error status or
 * because the server couldn't be reached.
 */
public class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** Status used when no HTTP response was received at all. */
    public static final int NO_RESPONSE = 0;

    /** The HTTP status of the failed request, or {@link #NO_RESPONSE}. */
    private final int statusCode;

    /**
     * Creates the exception.
     *
     * @param statusCode HTTP status, or {@link #NO_RESPONSE}
     * @param message    message from the server's error body, or a description of the failure
     * @param cause      underlying error, may be {@code null}
     */
    public ApiException(int statusCode, String message, Throwable cause) {
        super(message, cause);
        this.statusCode = statusCode;
    }

    /**
     * The HTTP status of the failed request.
     *
     * @return the status, or {@link #NO_RESPONSE} if the server didn't answer
     */
    public int statusCode() {
        return statusCode;
    }
}
