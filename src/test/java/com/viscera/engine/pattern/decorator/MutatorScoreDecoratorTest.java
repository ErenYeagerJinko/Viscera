package com.viscera.engine.pattern.decorator;

import com.viscera.engine.scoring.BaseScoreCalculator;
import com.viscera.engine.scoring.ScoreCalculator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MutatorScoreDecoratorTest {

    private ScoreCalculator baseCalculator;

    @BeforeEach
    void setUp() {
        baseCalculator = new BaseScoreCalculator();
    }

    @Test
    @DisplayName("Should apply default +25% mutator multiplier to floor score")
    void testDefaultMutatorMultiplier() {
        MutatorScoreDecorator decorator = new MutatorScoreDecorator(baseCalculator);

        assertEquals("Challenge Mutator", decorator.getMutatorName());
        assertEquals(MutatorScoreDecorator.DEFAULT_MUTATOR_MULTIPLIER, decorator.getScoreMultiplier(), 0.001);

        int baseScore = baseCalculator.calculateFloorScore(15, 10, 20, 0);
        int expectedScore = (int) Math.round(baseScore * 1.25);

        assertEquals(expectedScore, decorator.calculateFloorScore(15, 10, 20, 0));
    }

    @Test
    @DisplayName("Should apply named challenge mutator with custom multiplier")
    void testNamedCustomMutator() {
        MutatorScoreDecorator famine = new MutatorScoreDecorator(baseCalculator, "Famine", 1.35);

        assertEquals("Famine", famine.getMutatorName());
        assertEquals(1.35, famine.getScoreMultiplier(), 0.001);

        int baseScore = baseCalculator.calculateFloorScore(20, 20, 20, 0);
        int expectedScore = (int) Math.round(baseScore * 1.35);

        assertEquals(expectedScore, famine.calculateFloorScore(20, 20, 20, 0));
    }

    @Test
    @DisplayName("Should clamp floor score to non-negative integer")
    void testNonNegativeScoreFloor() {
        MutatorScoreDecorator decorator = new MutatorScoreDecorator(baseCalculator, "Brutal", 2.0);
        int score = decorator.calculateFloorScore(0, 50, 10, 40);
        assertTrue(score >= 0);
    }
}
