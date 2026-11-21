package com.viscera.orm.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * JPA entity representing a completed or active roguelike game run per GDD §8.6 and plan.md §2.2.1.
 *
 * <p>Maps to the {@code game_run} table with cascading one-to-many associations to
 * {@link FloorStatEntity}, {@link PossessionEntity}, and {@link RunRelicEntity}.</p>
 */
@Entity
@Table(name = "game_run")
public class GameRunEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "run_id", nullable = false, length = 64)
    private String runId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id")
    private PlayerEntity player;

    @Column(name = "seed", nullable = false)
    private long seed;

    @Column(name = "total_score", nullable = false)
    private int totalScore;

    @Column(name = "floors_cleared", nullable = false)
    private int floorsCleared;

    @Column(name = "total_lies_caught", nullable = false)
    private int totalLiesCaught;

    @Column(name = "is_completed", nullable = false)
    private boolean isCompleted;

    @Column(name = "created_at", nullable = false, length = 64)
    private String createdAt;

    @OneToMany(mappedBy = "run", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<FloorStatEntity> floorStats = new ArrayList<>();

    @OneToMany(mappedBy = "run", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PossessionEntity> possessions = new ArrayList<>();

    @OneToMany(mappedBy = "run", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RunRelicEntity> relics = new ArrayList<>();

    /**
     * Default constructor required by JPA specification.
     */
    public GameRunEntity() {
    }

    /**
     * Constructs a GameRunEntity with basic run metadata.
     *
     * @param runId unique run identifier (UUID)
     * @param player player profile associated with this run (can be null for guest runs)
     * @param seed 64-bit procedural generation seed
     * @param createdAt ISO-8601 run start timestamp string
     */
    public GameRunEntity(String runId, PlayerEntity player, long seed, String createdAt) {
        this.runId = runId;
        this.player = player;
        this.seed = seed;
        this.createdAt = createdAt;
    }

    public String getRunId() {
        return runId;
    }

    public void setRunId(String runId) {
        this.runId = runId;
    }

    public PlayerEntity getPlayer() {
        return player;
    }

    public void setPlayer(PlayerEntity player) {
        this.player = player;
    }

    public long getSeed() {
        return seed;
    }

    public void setSeed(long seed) {
        this.seed = seed;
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

    public List<FloorStatEntity> getFloorStats() {
        return floorStats;
    }

    public void setFloorStats(List<FloorStatEntity> floorStats) {
        this.floorStats = floorStats != null ? floorStats : new ArrayList<>();
    }

    public void addFloorStat(FloorStatEntity floorStat) {
        if (floorStat != null) {
            floorStats.add(floorStat);
            floorStat.setRun(this);
        }
    }

    public List<PossessionEntity> getPossessions() {
        return possessions;
    }

    public void setPossessions(List<PossessionEntity> possessions) {
        this.possessions = possessions != null ? possessions : new ArrayList<>();
    }

    public void addPossession(PossessionEntity possession) {
        if (possession != null) {
            possessions.add(possession);
            possession.setRun(this);
        }
    }

    public List<RunRelicEntity> getRelics() {
        return relics;
    }

    public void setRelics(List<RunRelicEntity> relics) {
        this.relics = relics != null ? relics : new ArrayList<>();
    }

    public void addRelic(RunRelicEntity relic) {
        if (relic != null) {
            relics.add(relic);
            relic.setRun(this);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        GameRunEntity that = (GameRunEntity) o;
        return Objects.equals(runId, that.runId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(runId);
    }

    @Override
    public String toString() {
        return "GameRunEntity{" +
                "runId='" + runId + '\'' +
                ", seed=" + seed +
                ", totalScore=" + totalScore +
                ", floorsCleared=" + floorsCleared +
                ", isCompleted=" + isCompleted +
                '}';
    }
}
