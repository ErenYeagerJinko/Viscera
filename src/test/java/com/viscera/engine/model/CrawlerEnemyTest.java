package com.viscera.engine.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CrawlerEnemyTest {

    @Test
    @DisplayName("CrawlerEnemy initializes with GDD-compliant stats")
    void testCrawlerStats() {
        CrawlerEnemy crawler = new CrawlerEnemy(new Position(5, 5));

        assertEquals("Crawler", crawler.getName());
        assertEquals(CrawlerEnemy.BASE_HP, crawler.getCurrentHp());
        assertEquals(20, crawler.getMaxHp());
        assertEquals(3, crawler.getAttackPower());
        assertEquals(3, crawler.getDetectionRadius());
        assertEquals(25, crawler.getBudgetCost());
        assertEquals(Direction.RIGHT, crawler.getPatrolDirection());
    }

    @Test
    @DisplayName("Patrol direction reverses upon obstacle collision")
    void testPatrolReversal() {
        CrawlerEnemy crawler = new CrawlerEnemy(new Position(0, 0));
        assertEquals(Direction.RIGHT, crawler.getPatrolDirection());

        crawler.reversePatrolDirection();
        assertEquals(Direction.LEFT, crawler.getPatrolDirection());

        crawler.reversePatrolDirection();
        assertEquals(Direction.RIGHT, crawler.getPatrolDirection());
    }

    @Test
    @DisplayName("Crawler moves every turn unalerted, but half-speed when alerted")
    void testTurnCadence() {
        CrawlerEnemy crawler = new CrawlerEnemy(new Position(0, 0));

        // When not alerted: can act every turn
        assertFalse(crawler.isAlerted());
        assertTrue(crawler.canActThisTurn(1));
        assertTrue(crawler.canActThisTurn(2));

        // When alerted: can only act on even turns (half speed)
        crawler.setAlerted(true);
        assertFalse(crawler.canActThisTurn(1));
        assertTrue(crawler.canActThisTurn(2));
        assertFalse(crawler.canActThisTurn(3));
        assertTrue(crawler.canActThisTurn(4));
    }
}
