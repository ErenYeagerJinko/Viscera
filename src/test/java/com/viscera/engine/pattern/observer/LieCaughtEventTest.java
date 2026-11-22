package com.viscera.engine.pattern.observer;

import com.viscera.engine.model.BatHost;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.TileType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LieCaughtEventTest {

    @Test
    @DisplayName("Should initialize lie caught event capturing discrepancy details")
    void testLieCaughtFields() {
        Position pos = new Position(5, 8);
        LieCaughtEvent event = new LieCaughtEvent(
                pos, TileType.FLOOR, TileType.SPIKES, "bat_01", "Bat", 15, 3
        );

        assertEquals("LIE_CAUGHT", event.getEventType());
        assertEquals(pos, event.getPosition());
        assertEquals(TileType.FLOOR, event.getBelievedType());
        assertEquals(TileType.SPIKES, event.getActualType());
        assertEquals("bat_01", event.getHostId());
        assertEquals("Bat", event.getHostName());
        assertEquals(15, event.getTrustPenalty());
        assertEquals(3, event.getTotalLiesCaught());
        assertTrue(event.getDescription().contains("Believed [FLOOR] but found true ground truth [SPIKES]"));
    }

    @Test
    @DisplayName("Should initialize cleanly from Host domain entity")
    void testHostInstanceConstructor() {
        Position pos = new Position(1, 1);
        BatHost bat = new BatHost("b1", pos);

        LieCaughtEvent event = new LieCaughtEvent(
                pos, TileType.FLOOR, TileType.POISON_VENT, bat, 1
        );

        assertEquals(pos, event.getPosition());
        assertEquals(TileType.FLOOR, event.getBelievedType());
        assertEquals(TileType.POISON_VENT, event.getActualType());
        assertEquals("b1", event.getHostId());
        assertEquals("Bat", event.getHostName());
        assertEquals(LieCaughtEvent.DEFAULT_TRUST_PENALTY, event.getTrustPenalty());
        assertEquals(1, event.getTotalLiesCaught());
    }

    @Test
    @DisplayName("Should verify equals, hashCode, and toString contracts")
    void testEqualsAndHashCode() {
        Position pos = new Position(2, 2);
        LieCaughtEvent e1 = new LieCaughtEvent(pos, TileType.FLOOR, TileType.WALL, "h1", "Host", 15, 1);
        LieCaughtEvent e2 = new LieCaughtEvent(pos, TileType.FLOOR, TileType.WALL, "h1", "Host", 15, 1);
        LieCaughtEvent e3 = new LieCaughtEvent(pos, TileType.FLOOR, TileType.SPIKES, "h1", "Host", 15, 1);

        assertEquals(e1, e2);
        assertNotEquals(e1, e3);
        assertEquals(e1.hashCode(), e2.hashCode());
        assertTrue(e1.toString().contains("LieCaughtEvent"));
    }
}
