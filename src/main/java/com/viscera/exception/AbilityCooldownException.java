package com.viscera.exception;

/**
 * Thrown when an ability activation is requested while the active host's ability
 * is still on cooldown (GDD §3.7).
 */
public class AbilityCooldownException extends GameEngineException {

    public AbilityCooldownException(String message) {
        super(message);
    }

    public AbilityCooldownException(String message, Throwable cause) {
        super(message, cause);
    }
}



