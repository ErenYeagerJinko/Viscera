package com.viscera.engine.pattern.observer;

import com.viscera.engine.model.Host;
import com.viscera.engine.model.Parasite;
import com.viscera.engine.model.Position;

import java.io.Serial;
import java.util.Objects;

/**
 * Event published when the parasite organism successfully infiltrates and possesses a host organism.
 * Captures possession strain damage, host metrics, and total swap counters.
 */
public class PossessedEvent extends GameEvent {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String EVENT_TYPE = "POSSESSED";

    private final String hostId;
    private final String hostName;
    private final String hostType;
    private final Position position;
    private final int strainCost;
    private final int swapsThisFloor;
    private final int totalSwaps;

    public PossessedEvent(String hostId, String hostName, String hostType, Position position,
                          int strainCost, int swapsThisFloor, int totalSwaps) {
        super(EVENT_TYPE, buildDescription(hostName, position, strainCost));
        this.hostId = Objects.requireNonNull(hostId, "hostId must not be null");
        this.hostName = (hostName != null) ? hostName : "Host";
        this.hostType = (hostType != null) ? hostType : "UnknownHost";
        this.position = position;
        this.strainCost = Math.max(0, strainCost);
        this.swapsThisFloor = Math.max(0, swapsThisFloor);
        this.totalSwaps = Math.max(0, totalSwaps);
    }

    public PossessedEvent(Parasite parasite, Host host) {
        this(
                Objects.requireNonNull(host, "host must not be null").getId(),
                host.getName(),
                host.getClass().getSimpleName(),
                host.getPosition(),
                parasite != null ? (1 + Math.max(0, parasite.getSwapsThisFloor() - 1)) : 1,
                parasite != null ? parasite.getSwapsThisFloor() : 1,
                parasite != null ? parasite.getTotalSwaps() : 1
        );
    }

    private static String buildDescription(String name, Position pos, int strain) {
        return "Parasite successfully possessed " + (name != null ? name : "Host") +
                " at " + pos + " (Incurred " + strain + " strain damage).";
    }

    public String getHostId() {
        return hostId;
    }

    public String getHostName() {
        return hostName;
    }

    public String getHostType() {
        return hostType;
    }

    public Position getPosition() {
        return position;
    }

    public int getStrainCost() {
        return strainCost;
    }

    public int getSwapsThisFloor() {
        return swapsThisFloor;
    }

    public int getTotalSwaps() {
        return totalSwaps;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        PossessedEvent that = (PossessedEvent) o;
        return strainCost == that.strainCost &&
                swapsThisFloor == that.swapsThisFloor &&
                totalSwaps == that.totalSwaps &&
                Objects.equals(hostId, that.hostId) &&
                Objects.equals(hostName, that.hostName) &&
                Objects.equals(hostType, that.hostType) &&
                Objects.equals(position, that.position);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), hostId, hostName, hostType, position, strainCost, swapsThisFloor, totalSwaps);
    }

    @Override
    public String toString() {
        return "PossessedEvent{" +
                "host='" + hostName + "' (" + hostType + ")" +
                ", pos=" + position +
                ", strain=" + strainCost +
                ", swapsThisFloor=" + swapsThisFloor +
                ", totalSwaps=" + totalSwaps +
                '}';
    }
}
