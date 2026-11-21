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
 * JPA entity representing relics collected during a run per GDD §8.6 and plan.md §2.2.1.
 *
 * <p>Maps to the {@code run_relic} table linked to {@link GameRunEntity}.</p>
 */
@Entity
@Table(name = "run_relic")
public class RunRelicEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "run_relic_id", nullable = false, length = 64)
    private String runRelicId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "run_id", nullable = false)
    private GameRunEntity run;

    @Column(name = "relic_type", nullable = false, length = 64)
    private String relicType;

    @Column(name = "acquired_floor", nullable = false)
    private int acquiredFloor;

    /**
     * Default constructor required by JPA specification.
     */
    public RunRelicEntity() {
    }

    /**
     * Constructs a fully initialized RunRelicEntity.
     *
     * @param runRelicId unique relic procurement record identifier (UUID)
     * @param run parent game run
     * @param relicType relic enum / identifier name
     * @param acquiredFloor floor index where the relic was obtained
     */
    public RunRelicEntity(String runRelicId, GameRunEntity run, String relicType, int acquiredFloor) {
        this.runRelicId = runRelicId;
        this.run = run;
        this.relicType = relicType;
        this.acquiredFloor = acquiredFloor;
    }

    public String getRunRelicId() {
        return runRelicId;
    }

    public void setRunRelicId(String runRelicId) {
        this.runRelicId = runRelicId;
    }

    public GameRunEntity getRun() {
        return run;
    }

    public void setRun(GameRunEntity run) {
        this.run = run;
    }

    public String getRelicType() {
        return relicType;
    }

    public void setRelicType(String relicType) {
        this.relicType = relicType;
    }

    public int getAcquiredFloor() {
        return acquiredFloor;
    }

    public void setAcquiredFloor(int acquiredFloor) {
        this.acquiredFloor = acquiredFloor;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        RunRelicEntity that = (RunRelicEntity) o;
        return Objects.equals(runRelicId, that.runRelicId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(runRelicId);
    }

    @Override
    public String toString() {
        return "RunRelicEntity{" +
                "runRelicId='" + runRelicId + '\'' +
                ", relicType='" + relicType + '\'' +
                ", acquiredFloor=" + acquiredFloor +
                '}';
    }
}
