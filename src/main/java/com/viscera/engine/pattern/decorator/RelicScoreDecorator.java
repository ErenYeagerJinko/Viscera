package com.viscera.engine.pattern.decorator;

import com.viscera.engine.model.Relic;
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

    public RelicScoreDecorator(ScoreCalculator wrapped) {
        this(wrapped, DEFAULT_BONUS_MULTIPLIER);
    }

    public RelicScoreDecorator(ScoreCalculator wrapped, double scoreMultiplier) {
        super(wrapped);
        this.scoreMultiplier = Math.max(0.0, scoreMultiplier);
        this.activeRelics = new ArrayList<>();
    }

    public RelicScoreDecorator(ScoreCalculator wrapped, List<Relic> relics) {
        super(wrapped);
        this.activeRelics = (relics != null) ? new ArrayList<>(relics) : new ArrayList<>();
        // 5% bonus per active relic
        this.scoreMultiplier = 1.0 + (this.activeRelics.size() * 0.05);
    }

    @Override
    public int calculateFloorScore(int hostLifeRemaining, int turnsTaken, int parTurns, int liesCaught) {
        int baseScore = super.calculateFloorScore(hostLifeRemaining, turnsTaken, parTurns, liesCaught);
        long scaledScore = Math.round(baseScore * scoreMultiplier);
        return (int) Math.max(0, scaledScore);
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
