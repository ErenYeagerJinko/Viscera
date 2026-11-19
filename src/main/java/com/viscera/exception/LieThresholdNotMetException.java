package com.viscera.exception;

/**
 * Thrown when a player attempts voluntary ejection before catching at least 2 lies
 * on the currently possessed host (GDD §3.5).
 */
public class LieThresholdNotMetException extends GameEngineException {

    public LieThresholdNotMetException(String message) {
        super(message);
    }

    public LieThresholdNotMetException(String message, Throwable cause) {
        super(message, cause);
    }
}



