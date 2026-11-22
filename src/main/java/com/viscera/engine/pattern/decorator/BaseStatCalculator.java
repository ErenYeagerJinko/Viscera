package com.viscera.engine.pattern.decorator;

import com.viscera.engine.model.Host;

import java.io.Serial;
import java.util.Objects;

/**
 * Concrete component implementation of StatCalculator providing unadorned baseline host statistics.
 * Serves as the innermost wrapped target in a decorator chain.
 */
public class BaseStatCalculator implements StatCalculator {
    @Serial
    private static final long serialVersionUID = 1L;

    public BaseStatCalculator() {
    }

    @Override
    public int calculateAttackDamage(Host host) {
        return host != null ? host.getBasicAttackDamage() : 0;
    }

    @Override
    public int calculateIncomingDamage(Host host, int incomingDamage) {
        return Math.max(0, incomingDamage);
    }

    @Override
    public float calculateBeliefAccuracy(Host host) {
        return host != null ? host.getBeliefAccuracy() : 0.50f;
    }

    @Override
    public int calculateLifeDrain(Host host) {
        return host != null ? host.getLifeDrainPerTurn() : 1;
    }

    @Override
    public int calculateAttackRange(Host host) {
        return host != null ? host.getBasicAttackRange() : 1;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        return o != null && getClass() == o.getClass();
    }

    @Override
    public int hashCode() {
        return Objects.hash(getClass());
    }

    @Override
    public String toString() {
        return "BaseStatCalculator{}";
    }
}
