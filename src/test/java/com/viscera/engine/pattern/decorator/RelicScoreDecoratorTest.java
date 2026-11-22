package com.viscera.engine.pattern.decorator;

import com.viscera.engine.model.Relic;
import com.viscera.engine.model.RelicType;
import com.viscera.engine.scoring.BaseScoreCalculator;
import com.viscera.engine.scoring.ScoreCalculator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RelicScoreDecoratorTest {

    private ScoreCalculator baseCalculator;

    @BeforeEach
    void setUp() {
        baseCalculator = new BaseScoreCalculator();
    }

    @Test
    @DisplayName("Should initialize cleanly with default fallback constructor")
    void testDefaultConstructor() {
        RelicScoreDecorator decorator = new RelicScoreDecorator();
        assertNotNull(decorator.getWrapped());
        assertEquals(RelicScoreDecorator.DEFAULT_BONUS_MULTIPLIER, decorator.getScoreMultiplier(), 0.001);
        assertTrue(decorator.getActiveRelics().isEmpty());
    }

    @Test
    @DisplayName("Should apply default 10% bonus multiplier to floor score")
    void testDefaultMultiplier() {
        RelicScoreDecorator decorator = new RelicScoreDecorator(baseCalculator);
        assertEquals(RelicScoreDecorator.DEFAULT_BONUS_MULTIPLIER, decorator.getScoreMultiplier(), 0.001);

        int baseScore = baseCalculator.calculateFloorScore(20, 20, 20, 0); // 500 + 40 = 540
        int expectedScore = (int) Math.round(baseScore * 1.10);

        assertEquals(expectedScore, decorator.calculateFloorScore(20, 20, 20, 0));
    }

    @Test
    @DisplayName("Should apply custom score multiplier")
    void testCustomMultiplier() {
        RelicScoreDecorator decorator = new RelicScoreDecorator(baseCalculator, 1.50);
        assertEquals(1.50, decorator.getScoreMultiplier(), 0.001);

        int baseScore = baseCalculator.calculateFloorScore(20, 20, 20, 0);
        int expectedScore = (int) Math.round(baseScore * 1.50);

        assertEquals(expectedScore, decorator.calculateFloorScore(20, 20, 20, 0));
    }

    @Test
    @DisplayName("Should sanitize NaN and Infinity multipliers to fallback defaults")
    void testSanitizeMultiplierNaNAndInfinity() {
        RelicScoreDecorator nanDec = new RelicScoreDecorator(baseCalculator, Double.NaN);
        assertEquals(1.0, nanDec.getScoreMultiplier(), 0.001);

        RelicScoreDecorator infDec = new RelicScoreDecorator(baseCalculator, Double.POSITIVE_INFINITY);
        assertEquals(1.0, infDec.getScoreMultiplier(), 0.001);

        RelicScoreDecorator negDec = new RelicScoreDecorator(baseCalculator, -5.0);
        assertEquals(1.0, negDec.getScoreMultiplier(), 0.001);
    }

    @Test
    @DisplayName("Should scale multiplier based on active relics list and filter null elements")
    void testRelicListScalingAndNullFiltering() {
        List<Relic> relicsWithNull = new ArrayList<>();
        relicsWithNull.add(new Relic(RelicType.IRON_PLATING));
        relicsWithNull.add(null);
        relicsWithNull.add(new Relic(RelicType.VIRAL_SYMBIOSIS));

        RelicScoreDecorator decorator = new RelicScoreDecorator(baseCalculator, relicsWithNull);

        // 2 valid relics -> 1.0 + (2 * 0.05) = 1.10
        assertEquals(1.10, decorator.getScoreMultiplier(), 0.001);
        assertEquals(2, decorator.getActiveRelics().size());
    }

    @Test
    @DisplayName("Should ensure floor score is never negative")
    void testNonNegativeScoreFloor() {
        RelicScoreDecorator decorator = new RelicScoreDecorator(baseCalculator, 0.5);
        int score = decorator.calculateFloorScore(0, 100, 10, 50); // Huge penalty
        assertTrue(score >= 0);
    }

    @Test
    @DisplayName("Should verify equals and hashCode contracts when wrapping BaseScoreCalculators")
    void testEqualsAndHashCode() {
        RelicScoreDecorator d1 = new RelicScoreDecorator(new BaseScoreCalculator(), 1.10);
        RelicScoreDecorator d2 = new RelicScoreDecorator(new BaseScoreCalculator(), 1.10);
        RelicScoreDecorator d3 = new RelicScoreDecorator(new BaseScoreCalculator(), 1.25);

        assertEquals(d1, d2);
        assertNotEquals(d1, d3);
        assertEquals(d1.hashCode(), d2.hashCode());
        assertTrue(d1.toString().contains("RelicScoreDecorator"));
    }
}
