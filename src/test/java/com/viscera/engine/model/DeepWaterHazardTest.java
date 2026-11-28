package com.viscera.engine.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DeepWaterHazardTest {

    @Test
    @DisplayName("Should initialize DeepWaterHazard with 1 damage and 2-turn penalty")
    void testInitialization() {
        DeepWaterHazard water = new DeepWaterHazard(new Position(7, 7));

        assertEquals("Deep Water", water.getName());
        assertEquals(1, water.getDamageOnContact());
        assertEquals(2, water.getMovementPenaltyTurns());
        assertFalse(water.isHiddenUntilVerified());
        assertFalse(water.isTriggered());
    }

    @Test
    @DisplayName("Should apply 1 contact damage to standard entity on step")
    void testStepStandardEntity() {
        DeepWaterHazard water = new DeepWaterHazard(new Position(1, 1));
        CrawlerEnemy crawler = new CrawlerEnemy(new Position(1, 1)); // 10 HP

        water.onEntityStep(crawler);

        assertTrue(water.isTriggered());
        assertEquals(19, crawler.getCurrentHp()); // 20 - 1
    }

    @Test
    @DisplayName("Should apply 2 contact damage to BatHost due to vulnerability")
    void testStepBatHost() {
        DeepWaterHazard water = new DeepWaterHazard(new Position(1, 1));
        BatHost bat = new BatHost(new Position(1, 1)); // 36 HP

        water.onEntityStep(bat);
        assertEquals(34, bat.getCurrentHp()); // 36 - 2
    }

    @Test
    @DisplayName("Should enforce minimum 1 turn penalty when updating penalty")
    void testSetMovementPenalty() {
        DeepWaterHazard water = new DeepWaterHazard(new Position(0, 0));
        water.setMovementPenaltyTurns(3);
        assertEquals(3, water.getMovementPenaltyTurns());

        water.setMovementPenaltyTurns(0);
        assertEquals(1, water.getMovementPenaltyTurns()); // clamped to 1
    }
}
