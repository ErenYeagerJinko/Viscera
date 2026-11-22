package com.viscera.engine.pattern.decorator;

import com.viscera.engine.model.Relic;
import com.viscera.engine.scoring.BaseScoreCalculator;
import com.viscera.engine.scoring.ScoreCalculator;

import java.io.Serial;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Decorator pattern implementation that modifies floor scores based on acquired relics.
 * Applies percentage-based score scaling (e.g. +10% per score-boosting relic or global relic bonus).
 */
public class RelicScoreDecorator extends ScoreCalculatorDecorator {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final double DEFAULT_BONUS_MULTIPLIER = 1.10; // +10% score bonus

    private final double scoreMultiplier;
    private final List<Relic> activeRelics;

    public RelicScoreDecorator() {
        this(new BaseScoreCalculator(), DEFAULT_BONUS_MULTIPLIER);
    }

    public RelicScoreDecorator(double scoreMultiplier) {
        this(new BaseScoreCalculator(), scoreMultiplier);
    }

    public RelicScoreDecorator(ScoreCalculator wrapped) {
        this(wrapped, DEFAULT_BONUS_MULTIPLIER);
    }

    public RelicScoreDecorator(ScoreCalculator wrapped, double scoreMultiplier) {
        super(wrapped);
        this.scoreMultiplier = sanitizeMultiplier(scoreMultiplier);
        this.activeRelics = new ArrayList<>();
    }

    public RelicScoreDecorator(ScoreCalculator wrapped, List<Relic> relics) {
        super(wrapped);
        this.activeRelics = (relics != null)
                ? new ArrayList<>(relics.stream().filter(Objects::nonNull).toList())
                : new ArrayList<>();
        // 5% bonus per active relic
        this.scoreMultiplier = sanitizeMultiplier(1.0 + (this.activeRelics.size() * 0.05));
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

    public double getScoreMultiplier() {
        return scoreMultiplier;
    }

    public List<Relic> getActiveRelics() {
        return Collections.unmodifiableList(activeRelics);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        RelicScoreDecorator that = (RelicScoreDecorator) o;
        return Double.compare(that.scoreMultiplier, scoreMultiplier) == 0 &&
                Objects.equals(wrapped, that.wrapped) &&
                Objects.equals(activeRelics, that.activeRelics);
    }

    @Override
    public int hashCode() {
        return Objects.hash(wrapped, scoreMultiplier, activeRelics);
    }

    @Override
    public String toString() {
        return "RelicScoreDecorator{" +
                "multiplier=" + scoreMultiplier +
                ", relicCount=" + activeRelics.size() +
                ", wrapped=" + wrapped +
                '}';
    }
}
