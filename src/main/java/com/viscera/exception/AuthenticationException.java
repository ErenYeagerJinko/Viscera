package com.viscera.exception;

/**
 * Thrown when administrator credential authentication fails (GDD §8.7).
 */
public class AuthenticationException extends VisceraException {

    public AuthenticationException(String message) {
        super(message);
    }

    public AuthenticationException(String message, Throwable cause) {
        super(message, cause);
    }
}



