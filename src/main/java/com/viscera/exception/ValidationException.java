package com.viscera.exception;

/**
 * Thrown when user or administrative input validation fails (e.g., duplicate username,
 * blank profile name, or invalid/negative balance stats) (GDD §8.8).
 */
public class ValidationException extends VisceraException {

    public ValidationException(String message) {
        super(message);
    }

    public ValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}



