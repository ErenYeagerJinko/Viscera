package com.viscera.api.dto;

import java.io.Serializable;
import java.util.Objects;

/**
 * Data Transfer Object representing a single leaderboard ranking entry per GDD §8.6 and plan.md §3.1.2.
 */
public class LeaderboardEntryDto implements Serializable {

    private static final long serialVersionUID = 1L;

    private String runId;
    private String username;
    private int totalScore;
    private int floorsCleared;
    private int totalLiesCaught;
    private long seed;
    private boolean isCompleted;
    private String createdAt;

    public LeaderboardEntryDto() {
    }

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

    public String getRunId() {
        return runId;
    }

    public void setRunId(String runId) {
        this.runId = runId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public int getTotalScore() {
        return totalScore;
    }

    public void setTotalScore(int totalScore) {
        this.totalScore = totalScore;
    }

    public int getFloorsCleared() {
        return floorsCleared;
    }

    public void setFloorsCleared(int floorsCleared) {
        this.floorsCleared = floorsCleared;
    }

    public int getTotalLiesCaught() {
        return totalLiesCaught;
    }

    public void setTotalLiesCaught(int totalLiesCaught) {
        this.totalLiesCaught = totalLiesCaught;
    }

    public long getSeed() {
        return seed;
    }

    public void setSeed(long seed) {
        this.seed = seed;
    }

    public boolean isCompleted() {
        return isCompleted;
    }

    public void setCompleted(boolean completed) {
        isCompleted = completed;
    }

    public String getCreatedAt() {
        return createdAt;
    }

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
