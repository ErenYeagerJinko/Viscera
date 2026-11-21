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
 * JPA entity representing host possession history during a run per GDD §8.6 and plan.md §2.2.1.
 *
 * <p>Maps to the {@code possession} table linked to {@link GameRunEntity}.</p>
 */
@Entity
@Table(name = "possession")
public class PossessionEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Column(name = "possession_id", nullable = false, length = 64)
    private String possessionId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "run_id", nullable = false)
    private GameRunEntity run;

    @Column(name = "host_type", nullable = false, length = 64)
    private String hostType;

    @Column(name = "turns_held", nullable = false)
    private int turnsHeld;

    @Column(name = "damage_absorbed", nullable = false)
    private int damageAbsorbed;

    @Column(name = "ejected", nullable = false)
    private boolean ejected;

    /**
     * Default constructor required by JPA specification.
     */
    public PossessionEntity() {
    }

    /**
     * Constructs a fully initialized PossessionEntity.
     *
     * @param possessionId unique possession event identifier (UUID)
     * @param run parent game run
     * @param hostType type name of host possessed (GUARD, BAT, SCOUT, MEDIC)
     * @param turnsHeld duration in turns host remained inhabited
     * @param damageAbsorbed total damage absorbed before host died or ejected
     * @param ejected whether parasite was forcibly ejected due to unverified lies
     */
    public PossessionEntity(String possessionId, GameRunEntity run, String hostType, int turnsHeld, int damageAbsorbed, boolean ejected) {
        this.possessionId = possessionId;
        this.run = run;
        this.hostType = hostType;
        this.turnsHeld = turnsHeld;
        this.damageAbsorbed = damageAbsorbed;
        this.ejected = ejected;
    }

    public String getPossessionId() {
        return possessionId;
    }

    public void setPossessionId(String possessionId) {
        this.possessionId = possessionId;
    }

    public GameRunEntity getRun() {
        return run;
    }

    public void setRun(GameRunEntity run) {
        this.run = run;
    }

    public String getHostType() {
        return hostType;
    }

    public void setHostType(String hostType) {
        this.hostType = hostType;
    }

    public int getTurnsHeld() {
        return turnsHeld;
    }

    public void setTurnsHeld(int turnsHeld) {
        this.turnsHeld = turnsHeld;
    }

    public int getDamageAbsorbed() {
        return damageAbsorbed;
    }

    public void setDamageAbsorbed(int damageAbsorbed) {
        this.damageAbsorbed = damageAbsorbed;
    }

    public boolean isEjected() {
        return ejected;
    }

    public void setEjected(boolean ejected) {
        this.ejected = ejected;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PossessionEntity that = (PossessionEntity) o;
        return Objects.equals(possessionId, that.possessionId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(possessionId);
    }

    @Override
    public String toString() {
        return "PossessionEntity{" +
                "possessionId='" + possessionId + '\'' +
                ", hostType='" + hostType + '\'' +
                ", turnsHeld=" + turnsHeld +
                ", damageAbsorbed=" + damageAbsorbed +
                ", ejected=" + ejected +
                '}';
    }
}
