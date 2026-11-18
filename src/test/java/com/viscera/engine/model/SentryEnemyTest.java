package com.viscera.engine.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SentryEnemyTest {

    @Test
    @DisplayName("SentryEnemy initializes with GDD-compliant stats")
    void testSentryStats() {
        SentryEnemy sentry = new SentryEnemy(new Position(10, 10));

        assertEquals("Sentry", sentry.getName());
        assertEquals(SentryEnemy.BASE_HP, sentry.getCurrentHp());
        assertEquals(14, sentry.getMaxHp());
        assertEquals(6, sentry.getAttackPower());
        assertEquals(5, sentry.getDetectionRadius());
        assertEquals(40, sentry.getBudgetCost());
        assertEquals(5, sentry.getBeamRange());
        assertEquals(Direction.UP, sentry.getFacingDirection());
        assertFalse(sentry.isBeamCharged());
    }

    @Test
    @DisplayName("rotateClockwise rotates vision cone 90 degrees")
    void testClockwiseRotation() {
        SentryEnemy sentry = new SentryEnemy(new Position(0, 0));
        assertEquals(Direction.UP, sentry.getFacingDirection());

        sentry.rotateClockwise();
        assertEquals(Direction.RIGHT, sentry.getFacingDirection());

        sentry.rotateClockwise();
        assertEquals(Direction.DOWN, sentry.getFacingDirection());

        sentry.rotateClockwise();
        assertEquals(Direction.LEFT, sentry.getFacingDirection());

        sentry.rotateClockwise();
        assertEquals(Direction.UP, sentry.getFacingDirection());
    }

    @Test
    @DisplayName("Sentry can act every turn to rotate or charge/fire beam")
    void testActionCadence() {
        SentryEnemy sentry = new SentryEnemy(new Position(0, 0));
        assertTrue(sentry.canActThisTurn(1));
        assertTrue(sentry.canActThisTurn(2));

        sentry.setBeamCharged(true);
        assertTrue(sentry.isBeamCharged());
    }
}
