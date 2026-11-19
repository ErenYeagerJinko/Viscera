package com.viscera.engine.model;

import java.io.Serial;

/**
 * Spike Hazard: Retractable floor spikes.
 * Deals 5 direct damage on contact.
 * Mimics an ordinary floor tile until verified by proximity, touch, or ability.
 */
public class SpikeHazard extends Hazard {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final int BASE_DAMAGE = 5;
    public static final int DEFAULT_HP = 1;

    public SpikeHazard(Position pos) {
        this("spike_" + System.identityHashCode(pos), pos);
    }

    public SpikeHazard(String id, Position pos) {
        super(id, "Spike Trap", pos, DEFAULT_HP, BASE_DAMAGE, true);
    }

    @Override
    public void onEntityStep(Entity entity) {
        if (entity == null || !entity.isAlive()) {
            return;
        }

        this.triggered = true;
        this.hiddenUntilVerified = false;

        int damage = damageOnContact;
        if (entity instanceof BatHost batHost) {
            batHost.takeHazardDamage(damage);
        } else {
            entity.takeDamage(damage);
        }
    }
}
