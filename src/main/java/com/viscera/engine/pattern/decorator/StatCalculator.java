package com.viscera.engine.pattern.decorator;

import com.viscera.engine.model.Host;

import java.io.Serializable;

/**
 * Strategy/Component interface for the Decorator pattern that calculates dynamic host statistics.
 * Allows passive relics and challenge mutators to modify host combat power, defense, accuracy,
 * and metabolic drain dynamically without mutating underlying entity domain classes.
 */
public interface StatCalculator extends Serializable {

    /**
     * Computes the effective basic attack damage of the host.
     *
     * @param host target host entity
     * @return effective attack damage
     */
    int calculateAttackDamage(Host host);

    /**
     * Computes the net incoming damage sustained by the host after defense reductions.
     *
     * @param host           defending host entity
     * @param incomingDamage raw incoming damage before mitigation
     * @return net damage to apply to hit points
     */
    int calculateIncomingDamage(Host host, int incomingDamage);

    /**
     * Computes the effective cognitive belief accuracy percentage of the host.
     *
     * @param host observing host entity
     * @return accuracy float clamped in range [0.0f, 1.0f]
     */
    float calculateBeliefAccuracy(Host host);

    /**
     * Computes the metabolic life drain applied to the host per turn.
     *
     * @param host possessed host entity
     * @return turn-based life drain amount
     */
    int calculateLifeDrain(Host host);

    /**
     * Computes the effective attack range of the host.
     *
     * @param host target host entity
     * @return attack range in tiles
     */
    default int calculateAttackRange(Host host) {
        return host != null ? host.getBasicAttackRange() : 1;
    }
}
