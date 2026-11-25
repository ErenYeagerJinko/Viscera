package com.viscera.api.dto;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Data Transfer Object representing a player action command submitted to the turn engine
 * per GDD §8.6 and plan.md §3.1.3.
 */
public class CommandRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** The command, for example MOVE, SKIP, ATTACK or RECALL. */
    private String commandType = "MOVE"; // MOVE, SKIP, WAIT, EJECT, ABILITY, RECALL
    /** The direction of a move, for example UP or LEFT. */
    private String direction;            // UP, DOWN, LEFT, RIGHT, NORTH, SOUTH, EAST, WEST
    /** The target column, for an attack. */
    private int targetX;
    /** The target row, for an attack. */
    private int targetY;

    /**
     * Creates an empty CommandRequest, for JSON.
     */
    public CommandRequest() {
    }

    /**
     * Creates a CommandRequest.
     *
     * @param commandType the command, for example MOVE, SKIP, ATTACK or RECALL
     */
    public CommandRequest(String commandType) {
        this.commandType = commandType;
    }

    /**
     * Creates a CommandRequest.
     *
     * @param commandType the command, for example MOVE, SKIP, ATTACK or RECALL
     * @param direction the direction of a move, for example UP or LEFT
     */
    public CommandRequest(String commandType, String direction) {
        this.commandType = commandType;
        this.direction = (direction != null) ? direction.trim().toUpperCase() : null;
    }

    /**
     * Creates a CommandRequest.
     *
     * @param commandType the command, for example MOVE, SKIP, ATTACK or RECALL
     * @param direction the direction of a move, for example UP or LEFT
     * @param targetX the target column, for an attack
     * @param targetY the target row, for an attack
     */
    public CommandRequest(String commandType, String direction, int targetX, int targetY) {
        this.commandType = commandType;
        this.direction = (direction != null) ? direction.trim().toUpperCase() : null;
        this.targetX = targetX;
        this.targetY = targetY;
    }

    /**
     * The command, for example MOVE, SKIP, ATTACK or RECALL.
     *
     * @return the command, for example MOVE, SKIP, ATTACK or RECALL
     */
    public String getCommandType() {
        return commandType;
    }

    /**
     * Sets the command, for example MOVE, SKIP, ATTACK or RECALL.
     *
     * @param commandType the command, for example MOVE, SKIP, ATTACK or RECALL
     */
    public void setCommandType(String commandType) {
        this.commandType = commandType;
    }

    /**
     * The direction of a move, for example UP or LEFT.
     *
     * @return the direction of a move, for example UP or LEFT
     */
    public String getDirection() {
        return direction;
    }

    /**
     * Sets the direction of a move, for example UP or LEFT.
     *
     * @param direction the direction of a move, for example UP or LEFT
     */
    public void setDirection(String direction) {
        this.direction = (direction != null) ? direction.trim().toUpperCase() : null;
    }

    /**
     * The target column, for an attack.
     *
     * @return the target column, for an attack
     */
    public int getTargetX() {
        return targetX;
    }

    /**
     * Sets the target column, for an attack.
     *
     * @param targetX the target column, for an attack
     */
    public void setTargetX(int targetX) {
        this.targetX = targetX;
    }

    /**
     * The target row, for an attack.
     *
     * @return the target row, for an attack
     */
    public int getTargetY() {
        return targetY;
    }

    /**
     * Sets the target row, for an attack.
     *
     * @param targetY the target row, for an attack
     */
    public void setTargetY(int targetY) {
        this.targetY = targetY;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CommandRequest that = (CommandRequest) o;
        return targetX == that.targetX &&
                targetY == that.targetY &&
                Objects.equals(commandType, that.commandType) &&
                Objects.equals(direction, that.direction);
    }

    @Override
    public int hashCode() {
        return Objects.hash(commandType, direction, targetX, targetY);
    }

    @Override
    public String toString() {
        return "CommandRequest{" +
                "commandType='" + commandType + '\'' +
                ", direction='" + direction + '\'' +
                ", targetX=" + targetX +
                ", targetY=" + targetY +
                '}';
    }
}
