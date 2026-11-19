package com.viscera.exception;

/**
 * Exception base class for all turn simulation, movement, ability, and procedural
 * generation rule violations within the core game engine.
 */
public class GameEngineException extends VisceraException {

    public GameEngineException(String message) {
        super(message);
    }

    public GameEngineException(String message, Throwable cause) {
        super(message, cause);
    }
}



