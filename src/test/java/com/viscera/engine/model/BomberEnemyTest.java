package com.viscera.engine.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BomberEnemyTest {

    @Test
    @DisplayName("Should initialize with correct base attributes")
    void testInitialization() {
        Position pos = new Position(5, 5);
        BomberEnemy bomber = new BomberEnemy(pos);

        assertEquals("Bomber", bomber.getName());
        assertEquals(16, bomber.getMaxHp());
        assertEquals(16, bomber.getCurrentHp());
        assertEquals(10, bomber.getAttackPower());
        assertEquals(4, bomber.getDetectionRadius());
        assertEquals(35, bomber.getBudgetCost());
        assertFalse(bomber.isPrimed());
        assertFalse(bomber.isDetonated());
        assertTrue(bomber.isAlive());
    }

    @Test
    @DisplayName("Should calculate 3x3 explosion area correctly")
    void testExplosionArea() {
        Position center = new Position(10, 10);
        BomberEnemy bomber = new BomberEnemy(center);

        List<Position> area = bomber.getExplosionArea();
        assertEquals(9, area.size());
        assertTrue(area.contains(new Position(9, 9)));
        assertTrue(area.contains(new Position(10, 10)));
        assertTrue(area.contains(new Position(11, 11)));
        assertFalse(area.contains(new Position(8, 10)));
    }

    @Test
    @DisplayName("Should detonate manually and update alive state")
    void testManualDetonation() {
        BomberEnemy bomber = new BomberEnemy(new Position(2, 2));
        bomber.detonate();

        assertTrue(bomber.isDetonated());
        assertFalse(bomber.isAlive());
        assertEquals(0, bomber.getCurrentHp());
        assertFalse(bomber.canActThisTurn(1));
    }

    @Test
    @DisplayName("Should detonate automatically when taking lethal damage")
    void testDetonationOnDeath() {
        BomberEnemy bomber = new BomberEnemy(new Position(2, 2));
        bomber.takeDamage(16);

        assertFalse(bomber.isAlive());
        assertTrue(bomber.isDetonated());
    }
}
