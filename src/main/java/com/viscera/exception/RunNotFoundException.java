package com.viscera.exception;

/**
 * Thrown when an active game run session ID is not found in memory or persistent storage.
 */
public class RunNotFoundException extends ResourceNotFoundException {

    public RunNotFoundException(String message) {
        super(message);
    }

    public RunNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}



