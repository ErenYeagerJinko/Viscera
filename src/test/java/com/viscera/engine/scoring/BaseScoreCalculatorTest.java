package com.viscera.engine.scoring;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BaseScoreCalculatorTest {

    @Test
    @DisplayName("Should calculate floor score accurately according to GDD formula")
    void testStandardScoreCalculation() {
        BaseScoreCalculator calc = new BaseScoreCalculator();

        // 500 base + (2 * 20 HP) + (3 * (30 par - 20 turns)) - (15 * 2 lies)
        // = 500 + 40 + 30 - 30 = 540
        int score = calc.calculateFloorScore(20, 20, 30, 2);
        assertEquals(540, score);
    }

    @Test
    @DisplayName("Should award 0 par bonus when turns taken exceed par turns")
    void testOverParTurns() {
        BaseScoreCalculator calc = new BaseScoreCalculator();

        // 500 base + (2 * 10 HP) + (3 * 0) - (15 * 0 lies)
        // = 500 + 20 + 0 - 0 = 520
        int score = calc.calculateFloorScore(10, 45, 30, 0);
        assertEquals(520, score);
    }

    @Test
    @DisplayName("Should prevent total floor score from dropping below 0")
    void testScoreFloorZero() {
        BaseScoreCalculator calc = new BaseScoreCalculator();

        // Massive lie penalty: 500 - (15 * 50) = 500 - 750 = -250 -> clamped to 0
        int score = calc.calculateFloorScore(0, 50, 20, 50);
        assertEquals(0, score);
    }

    @Test
    @DisplayName("Should evaluate component bonuses individually")
    void testComponentBonuses() {
        BaseScoreCalculator calc = new BaseScoreCalculator();

        assertEquals(30, calc.calculateHpBonus(15));
        assertEquals(15, calc.calculateParEfficiencyBonus(25, 30)); // (30 - 25) * 3
        assertEquals(0, calc.calculateParEfficiencyBonus(35, 30));
        assertEquals(45, calc.calculateLiePenalty(3)); // 3 * 15
    }
}
