package com.viscera.engine.turn;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Encapsulates the complete outcome of a single turn execution cycle.
 * Conveys status flags, damage dealt, lie discovery, floor completion,
 * and event narrative to the presentation and service layers.
 */
public class TurnResult implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final boolean turnSuccessful;
    private final int damageDealtToPlayer;
    private final boolean lieCaught;
    private final boolean floorCompleted;
    private final boolean gameOver;
    private final String message;
    private final TurnPhase currentPhase;

    public TurnResult(boolean turnSuccessful, int damageDealtToPlayer,
                      boolean lieCaught, boolean floorCompleted,
                      boolean gameOver, String message) {
        this(turnSuccessful, damageDealtToPlayer, lieCaught, floorCompleted, gameOver, message, TurnPhase.POST_TURN_CHECK);
    }

    public TurnResult(boolean turnSuccessful, int damageDealtToPlayer,
                      boolean lieCaught, boolean floorCompleted,
                      boolean gameOver, String message, TurnPhase currentPhase) {
        this.turnSuccessful = turnSuccessful;
        this.damageDealtToPlayer = Math.max(0, damageDealtToPlayer);
        this.lieCaught = lieCaught;
        this.floorCompleted = floorCompleted;
        this.gameOver = gameOver;
        this.message = (message != null) ? message : "";
        this.currentPhase = (currentPhase != null) ? currentPhase : TurnPhase.POST_TURN_CHECK;
    }

    public boolean isTurnSuccessful() {
        return turnSuccessful;
    }

    public int getDamageDealtToPlayer() {
        return damageDealtToPlayer;
    }

    public boolean isLieCaught() {
        return lieCaught;
    }

    public boolean isFloorCompleted() {
        return floorCompleted;
    }

    public boolean isGameOver() {
        return gameOver;
    }

    public String getMessage() {
        return message;
    }

    public TurnPhase getCurrentPhase() {
        return currentPhase;
    }

    public static TurnResult failure(String message) {
        return new TurnResult(false, 0, false, false, false, message, TurnPhase.PLAYER_INPUT);
    }

    public static TurnResult success(String message) {
        return new TurnResult(true, 0, false, false, false, message, TurnPhase.POST_TURN_CHECK);
    }

    public static TurnResult floorComplete(String message) {
        return new TurnResult(true, 0, false, true, false, message, TurnPhase.POST_TURN_CHECK);
    }

    public static TurnResult gameOver(String message) {
        return new TurnResult(true, 0, false, false, true, message, TurnPhase.POST_TURN_CHECK);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TurnResult that = (TurnResult) o;
        return turnSuccessful == that.turnSuccessful &&
                damageDealtToPlayer == that.damageDealtToPlayer &&
                lieCaught == that.lieCaught &&
                floorCompleted == that.floorCompleted &&
                gameOver == that.gameOver &&
                Objects.equals(message, that.message) &&
                currentPhase == that.currentPhase;
    }

    @Override
    public int hashCode() {
        return Objects.hash(turnSuccessful, damageDealtToPlayer, lieCaught, floorCompleted, gameOver, message, currentPhase);
    }

    @Override
    public String toString() {
        return "TurnResult{" +
                "success=" + turnSuccessful +
                ", damageToPlayer=" + damageDealtToPlayer +
                ", lieCaught=" + lieCaught +
                ", floorCompleted=" + floorCompleted +
                ", gameOver=" + gameOver +
                ", phase=" + currentPhase +
                ", message='" + message + '\'' +
                '}';
    }
}
