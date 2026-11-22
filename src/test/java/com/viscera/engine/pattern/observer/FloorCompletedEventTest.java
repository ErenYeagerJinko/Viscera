package com.viscera.engine.pattern.observer;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FloorCompletedEventTest {

    @Test
    @DisplayName("Should initialize performance metrics and evaluate par and survival helpers")
    void testFloorCompletedFields() {
        FloorCompletedEvent event = new FloorCompletedEvent(
                2, 28, 35, 1, 620, 18, "Bat"
        );

        assertEquals("FLOOR_COMPLETED", event.getEventType());
        assertEquals(2, event.getFloorNumber());
        assertEquals(28, event.getTurnsTaken());
        assertEquals(35, event.getParTurns());
        assertEquals(1, event.getLiesCaught());
        assertEquals(620, event.getFloorScore());
        assertEquals(18, event.getHostHpRemaining());
        assertEquals("Bat", event.getHostType());

        assertTrue(event.isUnderPar());
        assertTrue(event.isHostSurviving());
        assertTrue(event.getDescription().contains("Floor 2 cleared in 28 turns"));
    }

    @Test
    @DisplayName("Should handle hostless or overtime floor completions")
    void testHostlessAndOverPar() {
        FloorCompletedEvent event = new FloorCompletedEvent(
                1, 45, 30, 3, 350, 0, "HOSTLESS"
        );

        assertFalse(event.isUnderPar());
        assertFalse(event.isHostSurviving());
    }

    @Test
    @DisplayName("Should initialize via convenience constructor")
    void testConvenienceConstructor() {
        FloorCompletedEvent event = new FloorCompletedEvent(3, 20, 580);

        assertEquals(3, event.getFloorNumber());
        assertEquals(20, event.getTurnsTaken());
        assertEquals(580, event.getFloorScore());
        assertEquals("HOSTLESS", event.getHostType());
    }

    @Test
    @DisplayName("Should verify equals, hashCode, and toString contracts")
    void testEqualsAndHashCode() {
        FloorCompletedEvent e1 = new FloorCompletedEvent(1, 20, 25, 0, 500, 10, "Guard");
        FloorCompletedEvent e2 = new FloorCompletedEvent(1, 20, 25, 0, 500, 10, "Guard");
        FloorCompletedEvent e3 = new FloorCompletedEvent(2, 20, 25, 0, 500, 10, "Guard");

        assertEquals(e1, e2);
        assertNotEquals(e1, e3);
        assertEquals(e1.hashCode(), e2.hashCode());
        assertTrue(e1.toString().contains("FloorCompletedEvent"));
    }
}
