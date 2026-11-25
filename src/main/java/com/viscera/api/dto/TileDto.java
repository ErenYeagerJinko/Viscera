package com.viscera.api.dto;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Data Transfer Object representing a single map tile in the subjective belief or objective floor view
 * per GDD §8.6 and plan.md §3.1.3.
 */
public class TileDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** The column. */
    private int x;
    /** The row. */
    private int y;
    /** What the tile looks like, for example FLOOR, WALL or UNKNOWN. */
    private String visualType = "FLOOR"; // FLOOR, WALL, SPIKE, POISON_VENT, DEEP_WATER, EXIT
    /** Whether the tile is only believed, so it is drawn shimmering. */
    private boolean isShimmering = false; // Cognitive deception hint
    /** Whether the tile has been seen for real. */
    private boolean isVerified = false;   // Ground truth confirmed by contact or LieDetector

    /**
     * Creates an empty TileDto, for JSON.
     */
    public TileDto() {
    }

    /**
     * Creates a TileDto.
     *
     * @param x the column
     * @param y the row
     * @param visualType what the tile looks like, for example FLOOR, WALL or UNKNOWN
     */
    public TileDto(int x, int y, String visualType) {
        this(x, y, visualType, false, false);
    }

    /**
     * Creates a TileDto.
     *
     * @param x the column
     * @param y the row
     * @param visualType what the tile looks like, for example FLOOR, WALL or UNKNOWN
     * @param isShimmering whether the tile is only believed, so it is drawn shimmering
     * @param isVerified whether the tile has been seen for real
     */
    public TileDto(int x, int y, String visualType, boolean isShimmering, boolean isVerified) {
        this.x = x;
        this.y = y;
        this.visualType = (visualType != null) ? visualType.toUpperCase() : "FLOOR";
        this.isShimmering = isShimmering;
        this.isVerified = isVerified;
    }

    /**
     * The column.
     *
     * @return the column
     */
    public int getX() {
        return x;
    }

    /**
     * Sets the column.
     *
     * @param x the column
     */
    public void setX(int x) {
        this.x = x;
    }

    /**
     * The row.
     *
     * @return the row
     */
    public int getY() {
        return y;
    }

    /**
     * Sets the row.
     *
     * @param y the row
     */
    public void setY(int y) {
        this.y = y;
    }

    /**
     * What the tile looks like, for example FLOOR, WALL or UNKNOWN.
     *
     * @return what the tile looks like, for example FLOOR, WALL or UNKNOWN
     */
    public String getVisualType() {
        return visualType;
    }

    /**
     * Sets what the tile looks like, for example FLOOR, WALL or UNKNOWN.
     *
     * @param visualType what the tile looks like, for example FLOOR, WALL or UNKNOWN
     */
    public void setVisualType(String visualType) {
        this.visualType = (visualType != null) ? visualType.toUpperCase() : "FLOOR";
    }

    /**
     * Whether the tile is only believed, so it is drawn shimmering.
     *
     * @return whether the tile is only believed, so it is drawn shimmering
     */
    public boolean isShimmering() {
        return isShimmering;
    }

    /**
     * Sets whether the tile is only believed, so it is drawn shimmering.
     *
     * @param shimmering whether the tile is only believed, so it is drawn shimmering
     */
    public void setShimmering(boolean shimmering) {
        isShimmering = shimmering;
    }

    /**
     * Whether the tile has been seen for real.
     *
     * @return whether the tile has been seen for real
     */
    public boolean isVerified() {
        return isVerified;
    }

    /**
     * Sets whether the tile has been seen for real.
     *
     * @param verified whether the tile has been seen for real
     */
    public void setVerified(boolean verified) {
        isVerified = verified;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TileDto tileDto = (TileDto) o;
        return x == tileDto.x &&
                y == tileDto.y &&
                isShimmering == tileDto.isShimmering &&
                isVerified == tileDto.isVerified &&
                Objects.equals(visualType, tileDto.visualType);
    }

    @Override
    public int hashCode() {
        return Objects.hash(x, y, visualType, isShimmering, isVerified);
    }

    @Override
    public String toString() {
        return "TileDto{" +
                "x=" + x +
                ", y=" + y +
                ", visualType='" + visualType + '\'' +
                ", isShimmering=" + isShimmering +
                ", isVerified=" + isVerified +
                '}';
    }
}
