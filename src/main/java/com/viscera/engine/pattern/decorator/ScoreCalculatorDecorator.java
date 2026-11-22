package com.viscera.engine.pattern.decorator;

import com.viscera.engine.scoring.BaseScoreCalculator;
import com.viscera.engine.scoring.ScoreCalculator;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Abstract decorator base class for wrapping a ScoreCalculator component.
 * Forwards baseline floor score calculations to the wrapped calculator,
 * enabling dynamic score modifiers (relic multipliers, mutators) via the GoF Decorator pattern.
 */
public abstract class ScoreCalculatorDecorator implements ScoreCalculator, Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    protected final ScoreCalculator wrapped;

    public ScoreCalculatorDecorator() {
        this(new BaseScoreCalculator());
    }

    public ScoreCalculatorDecorator(ScoreCalculator wrapped) {
        this.wrapped = Objects.requireNonNull(wrapped, "wrapped ScoreCalculator must not be null");
    }

    public ScoreCalculator getWrapped() {
        return wrapped;
    }

    @Override
    public int calculateFloorScore(int hostLifeRemaining, int turnsTaken, int parTurns, int liesCaught) {
        return wrapped.calculateFloorScore(hostLifeRemaining, turnsTaken, parTurns, liesCaught);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ScoreCalculatorDecorator that = (ScoreCalculatorDecorator) o;
        return Objects.equals(wrapped, that.wrapped);
    }

    @Override
    public int hashCode() {
        return Objects.hash(wrapped);
    }
}
