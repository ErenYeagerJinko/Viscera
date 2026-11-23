package com.viscera.api.dto;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Data Transfer Object requesting initialization of a new roguelike game run
 * per GDD §8.6 and plan.md §3.1.3.
 */
public class CreateRunRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private long seed;
    private String playerId;
    private String selectedHostType = "GUARD";
    private boolean isGuest = false;

    public CreateRunRequest() {
    }

    public CreateRunRequest(long seed, String playerId, String selectedHostType, boolean isGuest) {
        this.seed = seed;
        this.playerId = playerId;
        this.selectedHostType = (selectedHostType != null && !selectedHostType.trim().isEmpty())
                ? selectedHostType.trim().toUpperCase() : "GUARD";
        this.isGuest = isGuest;
    }

    public long getSeed() {
        return seed;
    }

    public void setSeed(long seed) {
        this.seed = seed;
    }

    public String getPlayerId() {
        return playerId;
    }

    public void setPlayerId(String playerId) {
        this.playerId = playerId;
    }

    public String getSelectedHostType() {
        return selectedHostType;
    }

    public void setSelectedHostType(String selectedHostType) {
        this.selectedHostType = (selectedHostType != null && !selectedHostType.trim().isEmpty())
                ? selectedHostType.trim().toUpperCase() : "GUARD";
    }

    public boolean isGuest() {
        return isGuest;
    }

    public void setGuest(boolean guest) {
        isGuest = guest;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CreateRunRequest that = (CreateRunRequest) o;
        return seed == that.seed &&
                isGuest == that.isGuest &&
                Objects.equals(playerId, that.playerId) &&
                Objects.equals(selectedHostType, that.selectedHostType);
    }

    @Override
    public int hashCode() {
        return Objects.hash(seed, playerId, selectedHostType, isGuest);
    }

    @Override
    public String toString() {
        return "CreateRunRequest{" +
                "seed=" + seed +
                ", playerId='" + playerId + '\'' +
                ", selectedHostType='" + selectedHostType + '\'' +
                ", isGuest=" + isGuest +
                '}';
    }
}
