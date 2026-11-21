package com.viscera.engine.pattern.observer;

import java.io.Serial;
import java.util.Objects;

/**
 * Event published when the player successfully reaches the exit door of a floor depth.
 * Encapsulates performance metrics, par turn efficiency, score calculation, and host status.
 */
public class FloorCompletedEvent extends GameEvent {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String EVENT_TYPE = "FLOOR_COMPLETED";

    private final int floorNumber;
    private final int turnsTaken;
    private final int parTurns;
    private final int liesCaught;
    private final int floorScore;
    private final int hostHpRemaining;
    private final String hostType;

    public FloorCompletedEvent(int floorNumber, int turnsTaken, int parTurns, int liesCaught,
                               int floorScore, int hostHpRemaining, String hostType) {
        super(EVENT_TYPE, buildDescription(floorNumber, turnsTaken, parTurns, floorScore));
        this.floorNumber = Math.max(1, floorNumber);
        this.turnsTaken = Math.max(0, turnsTaken);
        this.parTurns = Math.max(0, parTurns);
        this.liesCaught = Math.max(0, liesCaught);
        this.floorScore = Math.max(0, floorScore);
        this.hostHpRemaining = Math.max(0, hostHpRemaining);
        this.hostType = (hostType != null) ? hostType : "HOSTLESS";
    }

    public FloorCompletedEvent(int floorNumber, int turnsTaken, int floorScore) {
        this(floorNumber, turnsTaken, turnsTaken, 0, floorScore, 0, "HOSTLESS");
    }

    private static String buildDescription(int floor, int turns, int par, int score) {
        return "Floor " + floor + " cleared in " + turns + " turns (Par: " + par + ") with score: " + score;
    }

    public int getFloorNumber() {
        return floorNumber;
    }

    public int getTurnsTaken() {
        return turnsTaken;
    }

    public int getParTurns() {
        return parTurns;
    }

    public int getLiesCaught() {
        return liesCaught;
    }

    public int getFloorScore() {
        return floorScore;
    }

    public int getHostHpRemaining() {
        return hostHpRemaining;
    }

    public String getHostType() {
        return hostType;
    }

    public boolean isUnderPar() {
        return turnsTaken <= parTurns;
    }

    public boolean isHostSurviving() {
        return hostHpRemaining > 0 && !"HOSTLESS".equalsIgnoreCase(hostType);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        FloorCompletedEvent that = (FloorCompletedEvent) o;
        return floorNumber == that.floorNumber &&
                turnsTaken == that.turnsTaken &&
                parTurns == that.parTurns &&
                liesCaught == that.liesCaught &&
                floorScore == that.floorScore &&
                hostHpRemaining == that.hostHpRemaining &&
                Objects.equals(hostType, that.hostType);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), floorNumber, turnsTaken, parTurns, liesCaught, floorScore, hostHpRemaining, hostType);
    }

    @Override
    public String toString() {
        return "FloorCompletedEvent{" +
                "floor=" + floorNumber +
                ", turns=" + turnsTaken + "/" + parTurns +
                ", lies=" + liesCaught +
                ", score=" + floorScore +
                ", host=" + hostType + " (" + hostHpRemaining + " HP)" +
                '}';
    }
}
