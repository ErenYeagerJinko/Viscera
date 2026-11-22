package com.viscera.engine.pattern.decorator;

import com.viscera.engine.scoring.ScoreCalculator;

import java.io.Serial;
import java.util.Objects;

/**
 * Decorator pattern implementation applying difficulty challenge mutator multipliers
 * (e.g. Famine +25% score, Short Memory +15% score) to the floor score calculation.
 */
public class MutatorScoreDecorator extends ScoreCalculatorDecorator {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final double DEFAULT_MUTATOR_MULTIPLIER = 1.25; // +25% score bonus for challenge runs

    private final String mutatorName;
    private final double scoreMultiplier;

    public MutatorScoreDecorator(ScoreCalculator wrapped) {
        this(wrapped, "Challenge Mutator", DEFAULT_MUTATOR_MULTIPLIER);
    }

    public MutatorScoreDecorator(ScoreCalculator wrapped, double scoreMultiplier) {
        this(wrapped, "Custom Mutator", scoreMultiplier);
    }

    public MutatorScoreDecorator(ScoreCalculator wrapped, String mutatorName, double scoreMultiplier) {
        super(wrapped);
        this.mutatorName = (mutatorName != null) ? mutatorName : "Unknown Mutator";
        this.scoreMultiplier = Math.max(0.0, scoreMultiplier);
    }

    @Override
    public int calculateFloorScore(int hostLifeRemaining, int turnsTaken, int parTurns, int liesCaught) {
        int baseScore = super.calculateFloorScore(hostLifeRemaining, turnsTaken, parTurns, liesCaught);
        long scaledScore = Math.round(baseScore * scoreMultiplier);
        return (int) Math.max(0, scaledScore);
    }

    public String getMutatorName() {
        return mutatorName;
    }

    public double getScoreMultiplier() {
        return scoreMultiplier;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MutatorScoreDecorator that = (MutatorScoreDecorator) o;
        return Double.compare(that.scoreMultiplier, scoreMultiplier) == 0 &&
                Objects.equals(wrapped, that.wrapped) &&
                Objects.equals(mutatorName, that.mutatorName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(wrapped, mutatorName, scoreMultiplier);
    }

    @Override
    public String toString() {
        return "MutatorScoreDecorator{" +
                "name='" + mutatorName + '\'' +
                ", multiplier=" + scoreMultiplier +
                ", wrapped=" + wrapped +
                '}';
    }
}
