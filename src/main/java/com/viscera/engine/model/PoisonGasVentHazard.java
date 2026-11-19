package com.viscera.engine.model;

import java.io.Serial;

/**
 * Poison Gas Vent Hazard: Toxic floor grille.
 * Deals 2 poison damage per turn over a 2-turn persistent cloud duration.
 * Discharges when stepped on, releasing lingering toxic fumes.
 */
public class PoisonGasVentHazard extends Hazard {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final int BASE_DAMAGE = 2;
    public static final int CLOUD_DURATION = 2;
    public static final int DEFAULT_HP = 1;

    private int cloudTurnsRemaining;

    public PoisonGasVentHazard(Position pos) {
        this("poison_vent_" + System.identityHashCode(pos), pos);
    }

    public PoisonGasVentHazard(String id, Position pos) {
        super(id, "Poison Gas Vent", pos, DEFAULT_HP, BASE_DAMAGE, true);
        this.cloudTurnsRemaining = 0;
    }

    public int getCloudTurnsRemaining() {
        return cloudTurnsRemaining;
    }

    public void setCloudTurnsRemaining(int cloudTurnsRemaining) {
        this.cloudTurnsRemaining = Math.max(0, cloudTurnsRemaining);
    }

    public boolean isCloudActive() {
        return cloudTurnsRemaining > 0;
    }

    public void decrementCloudTimer() {
        if (cloudTurnsRemaining > 0) {
            cloudTurnsRemaining--;
        }
    }

    @Override
    public void onEntityStep(Entity entity) {
        if (entity == null || !entity.isAlive()) {
            return;
        }

        this.triggered = true;
        this.hiddenUntilVerified = false;
        this.cloudTurnsRemaining = CLOUD_DURATION;

        applyPoisonDamage(entity);
    }

    /**
     * Applies damage to an entity standing within the active toxic cloud during a turn tick.
     *
     * @param entity the entity occupying the cloud tile
     */
    public void onTurnTick(Entity entity) {
        if (isCloudActive() && entity != null && entity.isAlive()) {
            applyPoisonDamage(entity);
            decrementCloudTimer();
        }
    }

    private void applyPoisonDamage(Entity entity) {
        int damage = damageOnContact;
        if (entity instanceof BatHost batHost) {
            batHost.takeHazardDamage(damage);
        } else {
            entity.takeDamage(damage);
        }
    }
}
