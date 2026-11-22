package com.viscera.engine.pattern.decorator;

import com.viscera.engine.scoring.BaseScoreCalculator;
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

    public MutatorScoreDecorator() {
        this(new BaseScoreCalculator(), "Challenge Mutator", DEFAULT_MUTATOR_MULTIPLIER);
    }

    public MutatorScoreDecorator(String mutatorName, double scoreMultiplier) {
        this(new BaseScoreCalculator(), mutatorName, scoreMultiplier);
    }

    public MutatorScoreDecorator(ScoreCalculator wrapped) {
        this(wrapped, "Challenge Mutator", DEFAULT_MUTATOR_MULTIPLIER);
    }

    public MutatorScoreDecorator(ScoreCalculator wrapped, double scoreMultiplier) {
        this(wrapped, "Custom Mutator", scoreMultiplier);
    }

    public MutatorScoreDecorator(ScoreCalculator wrapped, String mutatorName, double scoreMultiplier) {
        super(wrapped);
        this.mutatorName = (mutatorName != null && !mutatorName.trim().isEmpty()) ? mutatorName.trim() : "Unknown Mutator";
        this.scoreMultiplier = sanitizeMultiplier(scoreMultiplier);
    }

    private static double sanitizeMultiplier(double multiplier) {
        if (!Double.isFinite(multiplier) || multiplier < 0.0) {
            return 1.0;
        }
        return Math.min(100.0, multiplier);
    }

    @Override
    public int calculateFloorScore(int hostLifeRemaining, int turnsTaken, int parTurns, int liesCaught) {
        int baseScore = super.calculateFloorScore(hostLifeRemaining, turnsTaken, parTurns, liesCaught);
        long scaledScore = Math.round(baseScore * scoreMultiplier);
        long clampedScore = Math.min((long) Integer.MAX_VALUE, Math.max(0L, scaledScore));
        return (int) clampedScore;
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
