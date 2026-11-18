package com.viscera.exception;

/**
 * Thrown when a movement command attempts to move into a wall, out-of-bounds,
 * or an impassable obstacle (GDD §3.7).
 */
public class InvalidMoveException extends GameEngineException {

    public InvalidMoveException(String message) {
        super(message);
    }

    public InvalidMoveException(String message, Throwable cause) {
        super(message, cause);
    }
}
