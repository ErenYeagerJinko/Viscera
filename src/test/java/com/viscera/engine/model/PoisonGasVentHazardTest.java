package com.viscera.engine.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PoisonGasVentHazardTest {

    @Test
    @DisplayName("Should initialize PoisonGasVentHazard with 2 damage and inactive cloud")
    void testInitialization() {
        PoisonGasVentHazard vent = new PoisonGasVentHazard(new Position(3, 3));

        assertEquals("Poison Gas Vent", vent.getName());
        assertEquals(2, vent.getDamageOnContact());
        assertEquals(0, vent.getCloudTurnsRemaining());
        assertFalse(vent.isCloudActive());
        assertTrue(vent.isHiddenUntilVerified());
    }

    @Test
    @DisplayName("Should activate cloud and damage stepping entity")
    void testStepEntity() {
        PoisonGasVentHazard vent = new PoisonGasVentHazard(new Position(1, 1));
        CrawlerEnemy crawler = new CrawlerEnemy(new Position(1, 1)); // 10 HP

        vent.onEntityStep(crawler);

        assertTrue(vent.isTriggered());
        assertTrue(vent.isCloudActive());
        assertEquals(2, vent.getCloudTurnsRemaining());
        assertEquals(8, crawler.getCurrentHp()); // 10 - 2
    }

    @Test
    @DisplayName("Should inflict doubled damage to BatHost on contact")
    void testStepBatHost() {
        PoisonGasVentHazard vent = new PoisonGasVentHazard(new Position(1, 1));
        BatHost bat = new BatHost(new Position(1, 1)); // 18 HP

        vent.onEntityStep(bat);
        assertEquals(14, bat.getCurrentHp()); // 18 - (2 * 2) = 14
    }

    @Test
    @DisplayName("Should apply turn tick damage and decrement cloud timer until expired")
    void testTurnTick() {
        PoisonGasVentHazard vent = new PoisonGasVentHazard(new Position(1, 1));
        CrawlerEnemy crawler = new CrawlerEnemy(new Position(1, 1));

        vent.onEntityStep(crawler); // 8 HP left, 2 turns remaining

        // Tick 1
        vent.onTurnTick(crawler);
        assertEquals(6, crawler.getCurrentHp()); // 8 - 2
        assertEquals(1, vent.getCloudTurnsRemaining());
        assertTrue(vent.isCloudActive());

        // Tick 2
        vent.onTurnTick(crawler);
        assertEquals(4, crawler.getCurrentHp()); // 6 - 2
        assertEquals(0, vent.getCloudTurnsRemaining());
        assertFalse(vent.isCloudActive());

        // Tick 3: Cloud expired, no extra damage
        vent.onTurnTick(crawler);
        assertEquals(4, crawler.getCurrentHp());
    }
}
