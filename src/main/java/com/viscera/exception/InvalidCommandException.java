package com.viscera.exception;

/**
 * Thrown when an illegal, unrecognized, or out-of-turn command is submitted
 * to the turn engine (GDD §3.7).
 */
public class InvalidCommandException extends GameEngineException {

    public InvalidCommandException(String message) {
        super(message);
    }

    public InvalidCommandException(String message, Throwable cause) {
        super(message, cause);
    }
}



