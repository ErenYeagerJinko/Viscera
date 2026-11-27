package com.viscera.engine.belief;

import com.viscera.engine.model.Position;
import com.viscera.engine.model.TileType;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Represents the host's subjective cognitive perception of a specific floor tile.
 * May diverge from authoritative ground truth (isLie = true) until verified
 * through physical traversal, proximity, or sensory abilities.
 */
public class BeliefTile implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final Position position;
    private TileType believedType;
    private boolean verified;
    private boolean isLie;
    /** The false memory this lie belongs to: tiles of one patch share it; 0 for none (GDD D.4). */
    private int patch;

    public BeliefTile(Position position, TileType believedType, boolean isLie) {
        this.position = Objects.requireNonNull(position, "position must not be null");
        this.believedType = Objects.requireNonNull(believedType, "believedType must not be null");
        this.isLie = isLie;
        this.verified = false;
    }

    public Position getPosition() {
        return position;
    }

    public TileType getBelievedType() {
        return believedType;
    }

    public void setBelievedType(TileType believedType) {
        this.believedType = Objects.requireNonNull(believedType, "believedType must not be null");
    }

    public boolean isVerified() {
        return verified;
    }

    public void setVerified(boolean verified) {
        this.verified = verified;
    }

    public boolean isLie() {
        return isLie;
    }

    /**
     * The false memory (patch of lying tiles) this tile belongs to.
     *
     * @return the patch number, or 0 if the tile is not part of one
     */
    public int getPatch() {
        return patch;
    }

    /**
     * Puts the tile in a false memory.
     *
     * @param patch the patch number, above 0
     */
    public void setPatch(int patch) {
        this.patch = patch;
    }

    public boolean isDeceptive() {
        return isLie;
    }

    public void setLie(boolean isLie) {
        this.isLie = isLie;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BeliefTile that = (BeliefTile) o;
        return verified == that.verified &&
                isLie == that.isLie &&
                Objects.equals(position, that.position) &&
                believedType == that.believedType;
    }

    @Override
    public int hashCode() {
        return Objects.hash(position, believedType, verified, isLie);
    }

    @Override
    public String toString() {
        return "BeliefTile{" +
                "pos=" + position +
                ", believed=" + believedType +
                ", verified=" + verified +
                ", isLie=" + isLie +
                '}';
    }
}
