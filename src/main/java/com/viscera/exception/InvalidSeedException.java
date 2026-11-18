package com.viscera.exception;

/**
 * Thrown when an invalid or unparseable 64-bit seed string is provided
 * during run setup (GDD §5.4).
 */
public class InvalidSeedException extends GameEngineException {

    public InvalidSeedException(String message) {
        super(message);
    }

    public InvalidSeedException(String message, Throwable cause) {
        super(message, cause);
    }
}



