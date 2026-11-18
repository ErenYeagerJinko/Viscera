package com.viscera.exception;

/**
 * Thrown or triggered when a host's HP reaches 0 due to turn life drain or combat damage,
 * forcing ejection of the parasite (GDD §3.4).
 */
public class HostExhaustedException extends GameEngineException {

    public HostExhaustedException(String message) {
        super(message);
    }

    public HostExhaustedException(String message, Throwable cause) {
        super(message, cause);
    }
}



