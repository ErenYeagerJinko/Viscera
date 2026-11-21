package com.viscera.orm.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.Objects;

/**
 * JPA entity representing per-floor performance metrics within a run per GDD §8.6 and plan.md §2.2.1.
 *
 * <p>Maps to the {@code floor_stat} table linked directly to the parent {@link GameRunEntity}.</p>
 */
@Entity
@Table(name = "floor_stat")
public class FloorStatEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "floor_stat_id", nullable = false, length = 64)
    private String floorStatId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "run_id", nullable = false)
    private GameRunEntity run;

    @Column(name = "floor_number", nullable = false)
    private int floorNumber;

    @Column(name = "turns_taken", nullable = false)
    private int turnsTaken;

    @Column(name = "par_turns", nullable = false)
    private int parTurns;

    @Column(name = "lies_caught", nullable = false)
    private int liesCaught;

    @Column(name = "score", nullable = false)
    private int score;

    /**
     * Default constructor required by JPA specification.
     */
    public FloorStatEntity() {
    }

    /**
     * Constructs a fully initialized FloorStatEntity.
     *
     * @param floorStatId unique floor stat record identifier (UUID)
     * @param run parent game run
     * @param floorNumber floor sequence index (1-4)
     * @param turnsTaken total turns taken to clear or reach exit
     * @param parTurns computed par turn target
     * @param liesCaught discrepancies detected on this floor
     * @param score score points awarded for this floor
     */
    public FloorStatEntity(String floorStatId, GameRunEntity run, int floorNumber, int turnsTaken, int parTurns, int liesCaught, int score) {
        this.floorStatId = floorStatId;
        this.run = run;
        this.floorNumber = floorNumber;
        this.turnsTaken = turnsTaken;
        this.parTurns = parTurns;
        this.liesCaught = liesCaught;
        this.score = score;
    }

    public String getFloorStatId() {
        return floorStatId;
    }

    public void setFloorStatId(String floorStatId) {
        this.floorStatId = floorStatId;
    }

    public GameRunEntity getRun() {
        return run;
    }

    public void setRun(GameRunEntity run) {
        this.run = run;
    }

    public int getFloorNumber() {
        return floorNumber;
    }

    public void setFloorNumber(int floorNumber) {
        this.floorNumber = floorNumber;
    }

    public int getTurnsTaken() {
        return turnsTaken;
    }

    public void setTurnsTaken(int turnsTaken) {
        this.turnsTaken = turnsTaken;
    }

    public int getParTurns() {
        return parTurns;
    }

    public void setParTurns(int parTurns) {
        this.parTurns = parTurns;
    }

    public int getLiesCaught() {
        return liesCaught;
    }

    public void setLiesCaught(int liesCaught) {
        this.liesCaught = liesCaught;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        FloorStatEntity that = (FloorStatEntity) o;
        return Objects.equals(floorStatId, that.floorStatId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(floorStatId);
    }

    @Override
    public String toString() {
        return "FloorStatEntity{" +
                "floorStatId='" + floorStatId + '\'' +
                ", floorNumber=" + floorNumber +
                ", turnsTaken=" + turnsTaken +
                ", parTurns=" + parTurns +
                ", liesCaught=" + liesCaught +
                ", score=" + score +
                '}';
    }
}
