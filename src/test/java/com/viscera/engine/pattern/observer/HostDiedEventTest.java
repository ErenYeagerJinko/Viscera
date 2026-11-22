package com.viscera.engine.pattern.observer;

import com.viscera.engine.model.GuardHost;
import com.viscera.engine.model.Position;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HostDiedEventTest {

    @Test
    @DisplayName("Should initialize host death event fields correctly")
    void testHostDiedFields() {
        Position pos = new Position(4, 7);
        HostDiedEvent event = new HostDiedEvent(
                "host_guard", "Guard", pos, "METABOLIC_DRAIN", true
        );

        assertEquals("HOST_DIED", event.getEventType());
        assertEquals("host_guard", event.getHostId());
        assertEquals("Guard", event.getHostName());
        assertEquals(pos, event.getPosition());
        assertEquals("METABOLIC_DRAIN", event.getCauseOfDeath());
        assertTrue(event.wasActivePlayerHost());
        assertTrue(event.getDescription().contains("Guard perished from METABOLIC_DRAIN"));
    }

    @Test
    @DisplayName("Should initialize cleanly from Host domain entity")
    void testHostInstanceConstructor() {
        Position pos = new Position(2, 3);
        GuardHost host = new GuardHost("g1", pos);

        HostDiedEvent event = new HostDiedEvent(host, "COMBAT", false);

        assertEquals("g1", event.getHostId());
        assertEquals("Guard", event.getHostName());
        assertEquals(pos, event.getPosition());
        assertEquals("COMBAT", event.getCauseOfDeath());
        assertFalse(event.wasActivePlayerHost());
    }

    @Test
    @DisplayName("Should verify equals, hashCode, and toString contracts")
    void testEqualsAndHashCode() {
        Position pos = new Position(1, 1);
        HostDiedEvent e1 = new HostDiedEvent("h1", "Host", pos, "DRAIN", true);
        HostDiedEvent e2 = new HostDiedEvent("h1", "Host", pos, "DRAIN", true);
        HostDiedEvent e3 = new HostDiedEvent("h2", "Host", pos, "DRAIN", false);

        assertEquals(e1, e2);
        assertNotEquals(e1, e3);
        assertEquals(e1.hashCode(), e2.hashCode());
        assertTrue(e1.toString().contains("HostDiedEvent"));
    }
}
