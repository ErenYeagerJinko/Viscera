package com.viscera.exception;

/**
 * Thrown when an unauthorized client attempts to invoke a protected administrator endpoint
 * without a valid session token (GDD §8.7).
 */
public class UnauthorizedException extends VisceraException {

    public UnauthorizedException(String message) {
        super(message);
    }

    public UnauthorizedException(String message, Throwable cause) {
        super(message, cause);
    }
}



