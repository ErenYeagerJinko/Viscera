package com.viscera.engine.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SpikeHazardTest {

    @Test
    @DisplayName("Should initialize SpikeHazard with 5 damage and hidden state")
    void testInitialization() {
        Position pos = new Position(2, 3);
        SpikeHazard spikes = new SpikeHazard(pos);

        assertEquals("Spike Trap", spikes.getName());
        assertEquals(5, spikes.getDamageOnContact());
        assertTrue(spikes.isHiddenUntilVerified());
        assertFalse(spikes.isTriggered());
    }

    @Test
    @DisplayName("Should damage standard entity by 5 and reveal itself")
    void testStepStandardEntity() {
        SpikeHazard spikes = new SpikeHazard(new Position(1, 1));
        CrawlerEnemy crawler = new CrawlerEnemy(new Position(1, 1)); // 10 HP

        spikes.onEntityStep(crawler);

        assertTrue(spikes.isTriggered());
        assertFalse(spikes.isHiddenUntilVerified());
        assertEquals(15, crawler.getCurrentHp());
    }

    @Test
    @DisplayName("Should double damage when stepped on by BatHost")
    void testStepBatHostDoubleDamage() {
        SpikeHazard spikes = new SpikeHazard(new Position(1, 1));
        BatHost bat = new BatHost(new Position(1, 1)); // 36 HP

        spikes.onEntityStep(bat);

        assertTrue(spikes.isTriggered());
        assertEquals(26, bat.getCurrentHp()); // 36 - (5 * 2) = 26
    }

    @Test
    @DisplayName("Should ignore step if entity is null or dead")
    void testInvalidStep() {
        SpikeHazard spikes = new SpikeHazard(new Position(0, 0));
        spikes.onEntityStep(null);
        assertFalse(spikes.isTriggered());

        CrawlerEnemy deadCrawler = new CrawlerEnemy(new Position(0, 0));
        deadCrawler.takeDamage(100);
        spikes.onEntityStep(deadCrawler);
        assertFalse(spikes.isTriggered());
    }
}
