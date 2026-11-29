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

    /** The run's seed. */
    private long seed;
    /** The profile's id. */
    private String playerId;
    /** The host to start in, for example GUARD. */
    private String selectedHostType = "GUARD";
    /** Whether this is a guest run, which is not saved. */
    private boolean isGuest = false;
    /** Whether this is an explicit seed run (uses monster_home theme by default). */
    private boolean seedRun = false;
    /** Optional floor theme for custom seed runs. */
    private String seedTheme;

    /**
     * Creates an empty CreateRunRequest, for JSON.
     */
    public CreateRunRequest() {
    }

    /**
     * Creates a CreateRunRequest.
     *
     * @param seed the run's seed
     * @param playerId the profile's id
     * @param selectedHostType the host to start in, for example GUARD
     * @param isGuest whether this is a guest run, which is not saved
     */
    public CreateRunRequest(long seed, String playerId, String selectedHostType, boolean isGuest) {
        this.seed = seed;
        this.playerId = playerId;
        this.selectedHostType = (selectedHostType != null && !selectedHostType.trim().isEmpty())
                ? selectedHostType.trim().toUpperCase() : "GUARD";
        this.isGuest = isGuest;
    }

    /**
     * The run's seed.
     *
     * @return the run's seed
     */
    public long getSeed() {
        return seed;
    }

    /**
     * Sets the run's seed.
     *
     * @param seed the run's seed
     */
    public void setSeed(long seed) {
        this.seed = seed;
    }

    /**
     * The profile's id.
     *
     * @return the profile's id
     */
    public String getPlayerId() {
        return playerId;
    }

    /**
     * Sets the profile's id.
     *
     * @param playerId the profile's id
     */
    public void setPlayerId(String playerId) {
        this.playerId = playerId;
    }

    public boolean isSeedRun() {
        return seedRun;
    }

    public void setSeedRun(boolean seedRun) {
        this.seedRun = seedRun;
    }

    public String getSeedTheme() {
        return seedTheme;
    }

    public void setSeedTheme(String seedTheme) {
        this.seedTheme = seedTheme;
    }

    /**
     * The host to start in, for example GUARD.
     *
     * @return the host to start in, for example GUARD
     */
    public String getSelectedHostType() {
        return selectedHostType;
    }

    /**
     * Sets the host to start in, for example GUARD.
     *
     * @param selectedHostType the host to start in, for example GUARD
     */
    public void setSelectedHostType(String selectedHostType) {
        this.selectedHostType = (selectedHostType != null && !selectedHostType.trim().isEmpty())
                ? selectedHostType.trim().toUpperCase() : "GUARD";
    }

    /**
     * Whether this is a guest run, which is not saved.
     *
     * @return whether this is a guest run, which is not saved
     */
    public boolean isGuest() {
        return isGuest;
    }

    /**
     * Sets whether this is a guest run, which is not saved.
     *
     * @param guest whether this is a guest run, which is not saved
     */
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
