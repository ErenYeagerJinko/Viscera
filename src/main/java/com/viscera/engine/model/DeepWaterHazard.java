package com.viscera.engine.model;

import java.io.Serial;

/**
 * Deep Water Hazard: Submerged terrain.
 * Slows entity movement (consumes 2 turns to traverse) and drains 1 HP on entry.
 */
public class DeepWaterHazard extends Hazard {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final int BASE_DAMAGE = 1;
    public static final int MOVEMENT_PENALTY_TURNS = 2;
    public static final int DEFAULT_HP = 1;

    private int movementPenaltyTurns;

    public DeepWaterHazard(Position pos) {
        this("water_" + System.identityHashCode(pos), pos);
    }

    public DeepWaterHazard(String id, Position pos) {
        // Deep water is visibly water, but depth/penalty is verified upon stepping
        super(id, "Deep Water", pos, DEFAULT_HP, BASE_DAMAGE, false);
        this.movementPenaltyTurns = MOVEMENT_PENALTY_TURNS;
    }

    public int getMovementPenaltyTurns() {
        return movementPenaltyTurns;
    }

    public void setMovementPenaltyTurns(int movementPenaltyTurns) {
        this.movementPenaltyTurns = Math.max(1, movementPenaltyTurns);
    }

    @Override
    public void onEntityStep(Entity entity) {
        if (entity == null || !entity.isAlive()) {
            return;
        }

        this.triggered = true;
        this.hiddenUntilVerified = false;

        int damage = damageOnContact;
        if (entity instanceof Host host && host.isWaterwalk()) {
            return;
        }
        if (entity instanceof BatHost batHost) {
            batHost.takeHazardDamage(damage);
        } else {
            entity.takeDamage(damage);
        }
    }
}
