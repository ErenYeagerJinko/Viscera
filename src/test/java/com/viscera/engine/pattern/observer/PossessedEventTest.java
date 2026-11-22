package com.viscera.engine.pattern.observer;

import com.viscera.engine.model.GuardHost;
import com.viscera.engine.model.Parasite;
import com.viscera.engine.model.Position;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PossessedEventTest {

    @Test
    @DisplayName("Should initialize possession event metrics correctly")
    void testPossessedFields() {
        Position pos = new Position(3, 5);
        PossessedEvent event = new PossessedEvent(
                "scout_1", "Scout", "ScoutHost", pos, 2, 2, 5
        );

        assertEquals("POSSESSED", event.getEventType());
        assertEquals("scout_1", event.getHostId());
        assertEquals("Scout", event.getHostName());
        assertEquals("ScoutHost", event.getHostType());
        assertEquals(pos, event.getPosition());
        assertEquals(2, event.getStrainCost());
        assertEquals(2, event.getSwapsThisFloor());
        assertEquals(5, event.getTotalSwaps());
        assertTrue(event.getDescription().contains("Parasite successfully possessed Scout"));
    }

    @Test
    @DisplayName("Should initialize cleanly from live Parasite and Host entities")
    void testEntityConstructor() {
        Position pos = new Position(1, 1);
        Parasite parasite = new Parasite(pos);
        GuardHost host = new GuardHost("g_test", pos);

        parasite.possess(host);
        PossessedEvent event = new PossessedEvent(parasite, host);

        assertEquals(host.getId(), event.getHostId());
        assertEquals(host.getName(), event.getHostName());
        assertEquals("GuardHost", event.getHostType());
        assertEquals(pos, event.getPosition());
        assertEquals(1, event.getStrainCost()); // 1st swap -> 1 strain cost
        assertEquals(1, event.getSwapsThisFloor());
        assertEquals(1, event.getTotalSwaps());
    }

    @Test
    @DisplayName("Should verify equals, hashCode, and toString contracts")
    void testEqualsAndHashCode() {
        Position pos = new Position(1, 2);
        PossessedEvent e1 = new PossessedEvent("h1", "Host", "Type", pos, 1, 1, 1);
        PossessedEvent e2 = new PossessedEvent("h1", "Host", "Type", pos, 1, 1, 1);
        PossessedEvent e3 = new PossessedEvent("h2", "Host", "Type", pos, 1, 1, 1);

        assertEquals(e1, e2);
        assertNotEquals(e1, e3);
        assertEquals(e1.hashCode(), e2.hashCode());
        assertTrue(e1.toString().contains("PossessedEvent"));
    }
}
