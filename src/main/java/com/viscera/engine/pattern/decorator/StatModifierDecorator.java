package com.viscera.engine.pattern.decorator;

import com.viscera.engine.model.Host;

import java.io.Serial;
import java.util.Objects;

/**
 * Abstract decorator base class for wrapping a StatCalculator component.
 * Forwards baseline stat calculations to the wrapped component, allowing subclasses
 * to selectively decorate and modify specific attributes.
 */
public abstract class StatModifierDecorator implements StatCalculator {
    @Serial
    private static final long serialVersionUID = 1L;

    protected final StatCalculator wrapped;

    public StatModifierDecorator(StatCalculator wrapped) {
        this.wrapped = Objects.requireNonNull(wrapped, "wrapped StatCalculator must not be null");
    }

    public StatCalculator getWrapped() {
        return wrapped;
    }

    @Override
    public int calculateAttackDamage(Host host) {
        return wrapped.calculateAttackDamage(host);
    }

    @Override
    public int calculateIncomingDamage(Host host, int incomingDamage) {
        return wrapped.calculateIncomingDamage(host, incomingDamage);
    }

    @Override
    public float calculateBeliefAccuracy(Host host) {
        return wrapped.calculateBeliefAccuracy(host);
    }

    @Override
    public int calculateLifeDrain(Host host) {
        return wrapped.calculateLifeDrain(host);
    }

    @Override
    public int calculateAttackRange(Host host) {
        return wrapped.calculateAttackRange(host);
    }
}
