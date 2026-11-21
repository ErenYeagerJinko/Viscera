package com.viscera.engine.pattern.observer;

import com.viscera.engine.model.Host;
import com.viscera.engine.model.Position;

import java.io.Serial;
import java.util.Objects;

/**
 * Event published when a host organism's hit points reach zero.
 * Triggers host ejection into the hostless parasite state and starts
 * the 5-turn survival countdown.
 */
public class HostDiedEvent extends GameEvent {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String EVENT_TYPE = "HOST_DIED";

    private final String hostId;
    private final String hostName;
    private final Position position;
    private final String causeOfDeath;
    private final boolean wasActivePlayerHost;

    public HostDiedEvent(String hostId, String hostName, Position position,
                         String causeOfDeath, boolean wasActivePlayerHost) {
        super(EVENT_TYPE, buildDescription(hostName, causeOfDeath));
        this.hostId = Objects.requireNonNull(hostId, "hostId must not be null");
        this.hostName = (hostName != null) ? hostName : "Host";
        this.position = position;
        this.causeOfDeath = (causeOfDeath != null) ? causeOfDeath : "Exhaustion";
        this.wasActivePlayerHost = wasActivePlayerHost;
    }

    public HostDiedEvent(Host host, String causeOfDeath, boolean wasActivePlayerHost) {
        this(
                Objects.requireNonNull(host, "host must not be null").getId(),
                host.getName(),
                host.getPosition(),
                causeOfDeath,
                wasActivePlayerHost
        );
    }

    private static String buildDescription(String name, String cause) {
        return "Host " + (name != null ? name : "Unknown") + " perished from " +
                (cause != null ? cause : "fatal trauma") + ".";
    }

    public String getHostId() {
        return hostId;
    }

    public String getHostName() {
        return hostName;
    }

    public Position getPosition() {
        return position;
    }

    public String getCauseOfDeath() {
        return causeOfDeath;
    }

    public boolean wasActivePlayerHost() {
        return wasActivePlayerHost;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        HostDiedEvent that = (HostDiedEvent) o;
        return wasActivePlayerHost == that.wasActivePlayerHost &&
                Objects.equals(hostId, that.hostId) &&
                Objects.equals(hostName, that.hostName) &&
                Objects.equals(position, that.position) &&
                Objects.equals(causeOfDeath, that.causeOfDeath);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), hostId, hostName, position, causeOfDeath, wasActivePlayerHost);
    }

    @Override
    public String toString() {
        return "HostDiedEvent{" +
                "host='" + hostName + "' (" + hostId + ")" +
                ", pos=" + position +
                ", cause='" + causeOfDeath + '\'' +
                ", activePlayer=" + wasActivePlayerHost +
                '}';
    }
}
