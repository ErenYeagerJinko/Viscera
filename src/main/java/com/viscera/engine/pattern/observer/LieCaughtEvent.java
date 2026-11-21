package com.viscera.engine.pattern.observer;

import com.viscera.engine.model.Host;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.TileType;

import java.io.Serial;
import java.util.Objects;

/**
 * Event published when subjective belief diverges from ground truth reality,
 * exposing a cognitive lie. Decrements player trust and tracks caught lies.
 */
public class LieCaughtEvent extends GameEvent {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String EVENT_TYPE = "LIE_CAUGHT";
    public static final int DEFAULT_TRUST_PENALTY = 15;

    private final Position position;
    private final TileType believedType;
    private final TileType actualType;
    private final String hostId;
    private final String hostName;
    private final int trustPenalty;
    private final int totalLiesCaught;

    public LieCaughtEvent(Position position, TileType believedType, TileType actualType,
                          String hostId, String hostName, int trustPenalty, int totalLiesCaught) {
        super(EVENT_TYPE, buildDescription(position, believedType, actualType, hostName));
        this.position = Objects.requireNonNull(position, "position must not be null");
        this.believedType = (believedType != null) ? believedType : TileType.EMPTY;
        this.actualType = (actualType != null) ? actualType : TileType.EMPTY;
        this.hostId = hostId;
        this.hostName = (hostName != null) ? hostName : "Hostless";
        this.trustPenalty = Math.max(0, trustPenalty);
        this.totalLiesCaught = Math.max(0, totalLiesCaught);
    }

    public LieCaughtEvent(Position position, TileType believedType, TileType actualType,
                          Host host, int totalLiesCaught) {
        this(
                position,
                believedType,
                actualType,
                host != null ? host.getId() : null,
                host != null ? host.getName() : "Hostless",
                DEFAULT_TRUST_PENALTY,
                totalLiesCaught
        );
    }

    private static String buildDescription(Position pos, TileType believed, TileType actual, String host) {
        return "Cognitive deception exposed at " + pos + ": Believed [" + believed +
                "] but found true ground truth [" + actual + "] via " + host + ".";
    }

    public Position getPosition() {
        return position;
    }

    public TileType getBelievedType() {
        return believedType;
    }

    public TileType getActualType() {
        return actualType;
    }

    public String getHostId() {
        return hostId;
    }

    public String getHostName() {
        return hostName;
    }

    public int getTrustPenalty() {
        return trustPenalty;
    }

    public int getTotalLiesCaught() {
        return totalLiesCaught;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        LieCaughtEvent that = (LieCaughtEvent) o;
        return trustPenalty == that.trustPenalty &&
                totalLiesCaught == that.totalLiesCaught &&
                Objects.equals(position, that.position) &&
                believedType == that.believedType &&
                actualType == that.actualType &&
                Objects.equals(hostId, that.hostId) &&
                Objects.equals(hostName, that.hostName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), position, believedType, actualType, hostId, hostName, trustPenalty, totalLiesCaught);
    }

    @Override
    public String toString() {
        return "LieCaughtEvent{" +
                "pos=" + position +
                ", believed=" + believedType +
                ", actual=" + actualType +
                ", host='" + hostName + '\'' +
                ", penalty=" + trustPenalty +
                ", totalLies=" + totalLiesCaught +
                '}';
    }
}
