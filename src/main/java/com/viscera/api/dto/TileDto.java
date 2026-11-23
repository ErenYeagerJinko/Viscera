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

    private int x;
    private int y;
    private String visualType = "FLOOR"; // FLOOR, WALL, SPIKE, POISON_VENT, DEEP_WATER, EXIT
    private boolean isShimmering = false; // Cognitive deception hint
    private boolean isVerified = false;   // Ground truth confirmed by contact or LieDetector

    public TileDto() {
    }

    public TileDto(int x, int y, String visualType) {
        this(x, y, visualType, false, false);
    }

    public TileDto(int x, int y, String visualType, boolean isShimmering, boolean isVerified) {
        this.x = x;
        this.y = y;
        this.visualType = (visualType != null) ? visualType.toUpperCase() : "FLOOR";
        this.isShimmering = isShimmering;
        this.isVerified = isVerified;
    }

    public int getX() {
        return x;
    }

    public void setX(int x) {
        this.x = x;
    }

    public int getY() {
        return y;
    }

    public void setY(int y) {
        this.y = y;
    }

    public String getVisualType() {
        return visualType;
    }

    public void setVisualType(String visualType) {
        this.visualType = (visualType != null) ? visualType.toUpperCase() : "FLOOR";
    }

    public boolean isShimmering() {
        return isShimmering;
    }

    public void setShimmering(boolean shimmering) {
        isShimmering = shimmering;
    }

    public boolean isVerified() {
        return isVerified;
    }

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
