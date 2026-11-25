package com.viscera.api.dto;

import java.io.Serializable;
import java.util.Objects;

/**
 * Data Transfer Object representing a single leaderboard ranking entry per GDD §8.6 and plan.md §3.1.2.
 */
public class LeaderboardEntryDto implements Serializable {

    private static final long serialVersionUID = 1L;

    /** The run's id. */
    private String runId;
    /** The player's name. */
    private String username;
    /** The run's total score. */
    private int totalScore;
    /** Floors cleared. */
    private int floorsCleared;
    /** Lies caught over the whole run. */
    private int totalLiesCaught;
    /** The run's seed. */
    private long seed;
    /** Whether the run was won. */
    private boolean isCompleted;
    /** When it was created, as ISO-8601 text. */
    private String createdAt;

    /**
     * Creates an empty LeaderboardEntryDto, for JSON.
     */
    public LeaderboardEntryDto() {
    }

    /**
     * Creates a LeaderboardEntryDto.
     *
     * @param runId the run's id
     * @param username the player's name
     * @param totalScore the run's total score
     * @param floorsCleared floors cleared
     * @param totalLiesCaught lies caught over the whole run
     * @param seed the run's seed
     * @param isCompleted whether the run was won
     * @param createdAt when it was created, as ISO-8601 text
     */
    public LeaderboardEntryDto(String runId, String username, int totalScore, int floorsCleared,
                               int totalLiesCaught, long seed, boolean isCompleted, String createdAt) {
        this.runId = runId;
        this.username = username;
        this.totalScore = totalScore;
        this.floorsCleared = floorsCleared;
        this.totalLiesCaught = totalLiesCaught;
        this.seed = seed;
        this.isCompleted = isCompleted;
        this.createdAt = createdAt;
    }

    /**
     * The run's id.
     *
     * @return the run's id
     */
    public String getRunId() {
        return runId;
    }

    /**
     * Sets the run's id.
     *
     * @param runId the run's id
     */
    public void setRunId(String runId) {
        this.runId = runId;
    }

    /**
     * The player's name.
     *
     * @return the player's name
     */
    public String getUsername() {
        return username;
    }

    /**
     * Sets the player's name.
     *
     * @param username the player's name
     */
    public void setUsername(String username) {
        this.username = username;
    }

    /**
     * The run's total score.
     *
     * @return the run's total score
     */
    public int getTotalScore() {
        return totalScore;
    }

    /**
     * Sets the run's total score.
     *
     * @param totalScore the run's total score
     */
    public void setTotalScore(int totalScore) {
        this.totalScore = totalScore;
    }

    /**
     * Floors cleared.
     *
     * @return floors cleared
     */
    public int getFloorsCleared() {
        return floorsCleared;
    }

    /**
     * Sets floors cleared.
     *
     * @param floorsCleared floors cleared
     */
    public void setFloorsCleared(int floorsCleared) {
        this.floorsCleared = floorsCleared;
    }

    /**
     * Lies caught over the whole run.
     *
     * @return lies caught over the whole run
     */
    public int getTotalLiesCaught() {
        return totalLiesCaught;
    }

    /**
     * Sets lies caught over the whole run.
     *
     * @param totalLiesCaught lies caught over the whole run
     */
    public void setTotalLiesCaught(int totalLiesCaught) {
        this.totalLiesCaught = totalLiesCaught;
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
     * Whether the run was won.
     *
     * @return whether the run was won
     */
    public boolean isCompleted() {
        return isCompleted;
    }

    /**
     * Sets whether the run was won.
     *
     * @param completed whether the run was won
     */
    public void setCompleted(boolean completed) {
        isCompleted = completed;
    }

    /**
     * When it was created, as ISO-8601 text.
     *
     * @return when it was created, as ISO-8601 text
     */
    public String getCreatedAt() {
        return createdAt;
    }

    /**
     * Sets when it was created, as ISO-8601 text.
     *
     * @param createdAt when it was created, as ISO-8601 text
     */
    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        LeaderboardEntryDto that = (LeaderboardEntryDto) o;
        return Objects.equals(runId, that.runId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(runId);
    }

    @Override
    public String toString() {
        return "LeaderboardEntryDto{" +
                "runId='" + runId + '\'' +
                ", username='" + username + '\'' +
                ", totalScore=" + totalScore +
                ", floorsCleared=" + floorsCleared +
                ", isCompleted=" + isCompleted +
                '}';
    }
}
