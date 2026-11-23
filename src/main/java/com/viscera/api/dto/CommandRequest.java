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

    private String commandType = "MOVE"; // MOVE, SKIP, WAIT, EJECT, ABILITY, RECALL
    private String direction;            // UP, DOWN, LEFT, RIGHT, NORTH, SOUTH, EAST, WEST
    private int targetX;
    private int targetY;

    public CommandRequest() {
    }

    public CommandRequest(String commandType) {
        this.commandType = commandType;
    }

    public CommandRequest(String commandType, String direction) {
        this.commandType = commandType;
        this.direction = (direction != null) ? direction.trim().toUpperCase() : null;
    }

    public CommandRequest(String commandType, String direction, int targetX, int targetY) {
        this.commandType = commandType;
        this.direction = (direction != null) ? direction.trim().toUpperCase() : null;
        this.targetX = targetX;
        this.targetY = targetY;
    }

    public String getCommandType() {
        return commandType;
    }

    public void setCommandType(String commandType) {
        this.commandType = commandType;
    }

    public String getDirection() {
        return direction;
    }

    public void setDirection(String direction) {
        this.direction = (direction != null) ? direction.trim().toUpperCase() : null;
    }

    public int getTargetX() {
        return targetX;
    }

    public void setTargetX(int targetX) {
        this.targetX = targetX;
    }

    public int getTargetY() {
        return targetY;
    }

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
