package com.viscera.exception;

/**
 * Thrown when the parasite's 5-turn hostless grace period expires without possessing
 * a host, resulting in immediate game over (GDD §3.4).
 */
public class HostlessTimeoutException extends GameEngineException {

    public HostlessTimeoutException(String message) {
        super(message);
    }

    public HostlessTimeoutException(String message, Throwable cause) {
        super(message, cause);
    }
}



