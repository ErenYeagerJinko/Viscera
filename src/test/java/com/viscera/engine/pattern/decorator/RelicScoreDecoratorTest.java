package com.viscera.engine.pattern.decorator;

import com.viscera.engine.model.Relic;
import com.viscera.engine.model.RelicType;
import com.viscera.engine.scoring.BaseScoreCalculator;
import com.viscera.engine.scoring.ScoreCalculator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RelicScoreDecoratorTest {

    private ScoreCalculator baseCalculator;

    @BeforeEach
    void setUp() {
        baseCalculator = new BaseScoreCalculator();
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
    @DisplayName("Should scale multiplier based on active relics list (5% per relic)")
    void testRelicListScaling() {
        List<Relic> relics = List.of(
                new Relic(RelicType.IRON_PLATING),
                new Relic(RelicType.VIRAL_SYMBIOSIS)
        );
        RelicScoreDecorator decorator = new RelicScoreDecorator(baseCalculator, relics);

        // 1.0 + (2 * 0.05) = 1.10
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
}
