package com.viscera.engine.belief;

import com.viscera.engine.model.Position;
import com.viscera.engine.model.TileType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BeliefTileTest {

    @Test
    @DisplayName("Should initialize BeliefTile with subjective perception and lie flag")
    void testInitialization() {
        Position pos = new Position(3, 5);
        BeliefTile tile = new BeliefTile(pos, TileType.FLOOR, true);

        assertEquals(pos, tile.getPosition());
        assertEquals(TileType.FLOOR, tile.getBelievedType());
        assertTrue(tile.isLie());
        assertFalse(tile.isVerified());
    }

    @Test
    @DisplayName("Should update verified and lie status")
    void testStateUpdates() {
        BeliefTile tile = new BeliefTile(new Position(1, 1), TileType.WALL, false);

        tile.setVerified(true);
        assertTrue(tile.isVerified());

        tile.setLie(true);
        assertTrue(tile.isLie());

        tile.setBelievedType(TileType.SPIKES);
        assertEquals(TileType.SPIKES, tile.getBelievedType());
    }

    @Test
    @DisplayName("Should verify value-based equality and hash code")
    void testEquality() {
        Position pos = new Position(2, 2);
        BeliefTile t1 = new BeliefTile(pos, TileType.FLOOR, false);
        BeliefTile t2 = new BeliefTile(pos, TileType.FLOOR, false);
        BeliefTile t3 = new BeliefTile(pos, TileType.SPIKES, true);

        assertEquals(t1, t2);
        assertNotEquals(t1, t3);
        assertEquals(t1.hashCode(), t2.hashCode());
    }
}
