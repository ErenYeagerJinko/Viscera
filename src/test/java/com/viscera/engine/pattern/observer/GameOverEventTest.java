package com.viscera.engine.pattern.observer;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GameOverEventTest {

    @Test
    @DisplayName("Should initialize campaign victory game over event")
    void testVictoryEvent() {
        GameOverEvent event = new GameOverEvent(
                true, 2450, 4, 115, 2, "Warden Defeated", 987654L
        );

        assertEquals("GAME_OVER", event.getEventType());
        assertTrue(event.isVictory());
        assertEquals(2450, event.getFinalScore());
        assertEquals(4, event.getFloorsCleared());
        assertEquals(115, event.getTotalTurns());
        assertEquals(2, event.getTotalLiesCaught());
        assertEquals("Warden Defeated", event.getCauseOfDeath());
        assertEquals(987654L, event.getSeed());
        assertTrue(event.getDescription().contains("VICTORY"));
    }

    @Test
    @DisplayName("Should initialize player defeat game over event")
    void testDefeatEvent() {
        GameOverEvent event = new GameOverEvent(
                false, 820, 2, 60, 5, "Parasite expired without a host", 12345L
        );

        assertFalse(event.isVictory());
        assertEquals(820, event.getFinalScore());
        assertEquals("Parasite expired without a host", event.getCauseOfDeath());
        assertTrue(event.getDescription().contains("GAME OVER"));
    }

    @Test
    @DisplayName("Should initialize via convenience constructor")
    void testConvenienceConstructor() {
        GameOverEvent event = new GameOverEvent(false, 300, "Slain by Hunter");

        assertFalse(event.isVictory());
        assertEquals(300, event.getFinalScore());
        assertEquals("Slain by Hunter", event.getCauseOfDeath());
    }

    @Test
    @DisplayName("Should verify equals, hashCode, and toString contracts")
    void testEqualsAndHashCode() {
        GameOverEvent e1 = new GameOverEvent(true, 1000, 3, 50, 1, "Win", 42L);
        GameOverEvent e2 = new GameOverEvent(true, 1000, 3, 50, 1, "Win", 42L);
        GameOverEvent e3 = new GameOverEvent(false, 500, 1, 20, 0, "Loss", 42L);

        assertEquals(e1, e2);
        assertNotEquals(e1, e3);
        assertEquals(e1.hashCode(), e2.hashCode());
        assertTrue(e1.toString().contains("GameOverEvent"));
    }
}
