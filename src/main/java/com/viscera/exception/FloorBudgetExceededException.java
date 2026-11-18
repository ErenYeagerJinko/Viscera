package com.viscera.exception;

/**
 * Thrown by procedural generation if total enemy or hazard point costs exceed
 * the allowed floor budget (GDD §5.1).
 */
public class FloorBudgetExceededException extends GameEngineException {

    public FloorBudgetExceededException(String message) {
        super(message);
    }

    public FloorBudgetExceededException(String message, Throwable cause) {
        super(message, cause);
    }
}



