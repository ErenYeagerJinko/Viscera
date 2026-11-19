package com.viscera.engine.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HunterEnemyTest {

    @Test
    @DisplayName("Should initialize with correct base stats")
    void testInitialization() {
        Position pos = new Position(3, 4);
        HunterEnemy hunter = new HunterEnemy(pos);

        assertEquals("Hunter", hunter.getName());
        assertEquals(18, hunter.getMaxHp());
        assertEquals(18, hunter.getCurrentHp());
        assertEquals(5, hunter.getAttackPower());
        assertEquals(6, hunter.getDetectionRadius());
        assertEquals(50, hunter.getBudgetCost());
        assertNull(hunter.getLastKnownPlayerPosition());
        assertFalse(hunter.isEnrageMode());
        assertTrue(hunter.isAlive());
    }

    @Test
    @DisplayName("Should store and update last known player position")
    void testPlayerTracking() {
        HunterEnemy hunter = new HunterEnemy(new Position(1, 1));
        Position playerPos = new Position(5, 5);

        hunter.setLastKnownPlayerPosition(playerPos);
        assertEquals(playerPos, hunter.getLastKnownPlayerPosition());
    }

    @Test
    @DisplayName("Should trigger enrage mode when HP falls to half or below")
    void testEnrageTrigger() {
        HunterEnemy hunter = new HunterEnemy(new Position(1, 1));

        // Damage above threshold: 18 - 8 = 10 HP (> 9)
        hunter.takeDamage(8);
        assertFalse(hunter.isEnrageMode());

        // Damage at threshold: 10 - 1 = 9 HP (<= 9)
        hunter.takeDamage(1);
        assertTrue(hunter.isEnrageMode());
    }

    @Test
    @DisplayName("Should respect alive state in turn action")
    void testCanActThisTurn() {
        HunterEnemy hunter = new HunterEnemy(new Position(0, 0));
        assertTrue(hunter.canActThisTurn(1));

        hunter.takeDamage(18);
        assertFalse(hunter.isAlive());
        assertFalse(hunter.canActThisTurn(1));
    }
}
