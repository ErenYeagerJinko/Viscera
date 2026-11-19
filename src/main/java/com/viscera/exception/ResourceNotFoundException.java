package com.viscera.exception;

/**
 * Base exception thrown when a requested domain entity, profile, or run session
 * cannot be located in storage or memory.
 */
public class ResourceNotFoundException extends VisceraException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public ResourceNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}



