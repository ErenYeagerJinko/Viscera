package com.viscera.engine.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EnemyTest {

    static class DummyEnemy extends Enemy {
        public DummyEnemy(Position pos) {
            super("enemy_dummy", "DummyEnemy", pos, 12, 4, 3, 20);
        }

        @Override
        public boolean canActThisTurn(int turnCount) {
            return true;
        }
    }

    @Test
    @DisplayName("Enemy tracks attack power, detection radius, and budget cost")
    void testEnemyProperties() {
        DummyEnemy enemy = new DummyEnemy(new Position(1, 2));

        assertEquals(4, enemy.getAttackPower());
        assertEquals(3, enemy.getDetectionRadius());
        assertEquals(20, enemy.getBudgetCost());
        assertFalse(enemy.isAlerted());
        assertFalse(enemy.isTelegraphActive());
    }

    @Test
    @DisplayName("Telegraph markers can be set, checked, and cleared")
    void testTelegraphMarkers() {
        DummyEnemy enemy = new DummyEnemy(new Position(1, 2));
        Position moveTarget = new Position(1, 3);
        Position attackTarget = new Position(1, 4);

        enemy.setTelegraphedMove(moveTarget);
        enemy.setTelegraphedAttackTile(attackTarget);

        assertTrue(enemy.isTelegraphActive());
        assertEquals(moveTarget, enemy.getTelegraphedMove());
        assertEquals(attackTarget, enemy.getTelegraphedAttackTile());

        enemy.clearTelegraph();
        assertFalse(enemy.isTelegraphActive());
        assertNull(enemy.getTelegraphedMove());
        assertNull(enemy.getTelegraphedAttackTile());
    }

    @Test
    @DisplayName("Enemy alertness countdown decrements and clears alert status")
    void testAlertnessCountdown() {
        DummyEnemy enemy = new DummyEnemy(new Position(0, 0));

        enemy.setAlerted(true);
        enemy.setAlertTurnsRemaining(2);
        assertTrue(enemy.isAlerted());

        enemy.decrementAlertTurns();
        assertEquals(1, enemy.getAlertTurnsRemaining());
        assertTrue(enemy.isAlerted());

        enemy.decrementAlertTurns();
        assertEquals(0, enemy.getAlertTurnsRemaining());
        assertFalse(enemy.isAlerted());
    }
}
