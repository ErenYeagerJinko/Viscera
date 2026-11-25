package com.viscera.api.dto;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Body of every error response from the REST API. Never contains a stack trace.
 */
public class ErrorResponse implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** The HTTP status code. */
    private int statusCode;
    /** A message that is safe to show the player. */
    private String message;
    /** When it happened, in milliseconds since the epoch. */
    private long timestamp;

    /**
     * Creates an empty response, for JSON reading.
     */
    public ErrorResponse() {
    }

    /**
     * Creates a response.
     *
     * @param statusCode HTTP status code
     * @param message    short message that is safe to show the player
     * @param timestamp  time of the error in epoch milliseconds
     */
    public ErrorResponse(int statusCode, String message, long timestamp) {
        this.statusCode = statusCode;
        this.message = message;
        this.timestamp = timestamp;
    }

    /**
     * Creates a response stamped with the current time.
     *
     * @param statusCode HTTP status code
     * @param message    message for the client
     * @return the response
     */
    public static ErrorResponse of(int statusCode, String message) {
        return new ErrorResponse(statusCode, message, System.currentTimeMillis());
    }

    /**
     * Gets the HTTP status code.
     *
     * @return the status code
     */
    public int getStatusCode() {
        return statusCode;
    }

    /**
     * Sets the HTTP status code.
     *
     * @param statusCode the status code
     */
    public void setStatusCode(int statusCode) {
        this.statusCode = statusCode;
    }

    /**
     * Gets the message for the player.
     *
     * @return the message
     */
    public String getMessage() {
        return message;
    }

    /**
     * Sets the message for the player.
     *
     * @param message the message
     */
    public void setMessage(String message) {
        this.message = message;
    }

    /**
     * Gets the time of the error.
     *
     * @return epoch milliseconds
     */
    public long getTimestamp() {
        return timestamp;
    }

    /**
     * Sets the time of the error.
     *
     * @param timestamp epoch milliseconds
     */
    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ErrorResponse that)) {
            return false;
        }
        return statusCode == that.statusCode && timestamp == that.timestamp && Objects.equals(message, that.message);
    }

    @Override
    public int hashCode() {
        return Objects.hash(statusCode, message, timestamp);
    }

    @Override
    public String toString() {
        return "ErrorResponse{statusCode=" + statusCode + ", message='" + message + "'}";
    }
}
