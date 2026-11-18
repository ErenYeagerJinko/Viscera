package com.viscera.engine.model;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

public class Tile implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final Position position;
    private TileType actualType;
    private boolean verified;
    private boolean hazardTriggered;

    public Tile(Position position, TileType actualType) {
        this.position = Objects.requireNonNull(position, "position must not be null");
        this.actualType = Objects.requireNonNull(actualType, "actualType must not be null");
        this.verified = false;
        this.hazardTriggered = false;
    }

    public Position getPosition() {
        return position;
    }

    public TileType getActualType() {
        return actualType;
    }

    public void setActualType(TileType actualType) {
        this.actualType = Objects.requireNonNull(actualType, "actualType must not be null");
    }

    public boolean isVerified() {
        return verified;
    }

    public void setVerified(boolean verified) {
        this.verified = verified;
    }

    public boolean isHazardTriggered() {
        return hazardTriggered;
    }

    public void setHazardTriggered(boolean hazardTriggered) {
        this.hazardTriggered = hazardTriggered;
    }

    public boolean isPassable() {
        return actualType.isPassable();
    }

    public boolean blocksVision() {
        return actualType.isBlocksVision();
    }

    public boolean isHazard() {
        return actualType.isHazard();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Tile tile = (Tile) o;
        return verified == tile.verified &&
               hazardTriggered == tile.hazardTriggered &&
               position.equals(tile.position) &&
               actualType == tile.actualType;
    }

    @Override
    public int hashCode() {
        return Objects.hash(position, actualType, verified, hazardTriggered);
    }

    @Override
    public String toString() {
        return "Tile{" +
                "pos=" + position +
                ", type=" + actualType +
                ", verified=" + verified +
                (hazardTriggered ? ", triggered" : "") +
                '}';
    }
}
