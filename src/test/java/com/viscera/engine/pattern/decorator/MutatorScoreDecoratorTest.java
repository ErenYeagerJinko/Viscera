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
    @DisplayName("Should initialize cleanly with default fallback constructor")
    void testDefaultConstructor() {
        MutatorScoreDecorator decorator = new MutatorScoreDecorator();
        assertNotNull(decorator.getWrapped());
        assertEquals("Challenge Mutator", decorator.getMutatorName());
        assertEquals(MutatorScoreDecorator.DEFAULT_MUTATOR_MULTIPLIER, decorator.getScoreMultiplier(), 0.001);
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
    @DisplayName("Should sanitize NaN and Infinity multipliers to fallback defaults")
    void testSanitizeMultiplierNaNAndInfinity() {
        MutatorScoreDecorator nanDec = new MutatorScoreDecorator(baseCalculator, "NaN Test", Double.NaN);
        assertEquals(1.0, nanDec.getScoreMultiplier(), 0.001);

        MutatorScoreDecorator infDec = new MutatorScoreDecorator(baseCalculator, "Inf Test", Double.POSITIVE_INFINITY);
        assertEquals(1.0, infDec.getScoreMultiplier(), 0.001);

        MutatorScoreDecorator negDec = new MutatorScoreDecorator(baseCalculator, "Neg Test", -2.5);
        assertEquals(1.0, negDec.getScoreMultiplier(), 0.001);
    }

    @Test
    @DisplayName("Should clamp floor score to non-negative integer")
    void testNonNegativeScoreFloor() {
        MutatorScoreDecorator decorator = new MutatorScoreDecorator(baseCalculator, "Brutal", 2.0);
        int score = decorator.calculateFloorScore(0, 50, 10, 40);
        assertTrue(score >= 0);
    }

    @Test
    @DisplayName("Should verify equals and hashCode contracts when wrapping BaseScoreCalculators")
    void testEqualsAndHashCode() {
        MutatorScoreDecorator d1 = new MutatorScoreDecorator(new BaseScoreCalculator(), "Famine", 1.25);
        MutatorScoreDecorator d2 = new MutatorScoreDecorator(new BaseScoreCalculator(), "Famine", 1.25);
        MutatorScoreDecorator d3 = new MutatorScoreDecorator(new BaseScoreCalculator(), "Short Memory", 1.15);

        assertEquals(d1, d2);
        assertNotEquals(d1, d3);
        assertEquals(d1.hashCode(), d2.hashCode());
        assertTrue(d1.toString().contains("MutatorScoreDecorator"));
    }
}
