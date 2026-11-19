package com.viscera.engine.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TileTest {

    @Test
    @DisplayName("Tile initialization sets default unverified and untriggered state")
    void testInitialization() {
        Position pos = new Position(3, 4);
        Tile tile = new Tile(pos, TileType.FLOOR);

        assertEquals(pos, tile.getPosition());
        assertEquals(TileType.FLOOR, tile.getActualType());
        assertFalse(tile.isVerified());
        assertFalse(tile.isHazardTriggered());
        assertTrue(tile.isPassable());
        assertFalse(tile.blocksVision());
        assertFalse(tile.isHazard());
    }

    @Test
    @DisplayName("Tile verification and hazard trigger states can be updated")
    void testStateTransitions() {
        Tile tile = new Tile(new Position(1, 2), TileType.SPIKES);

        tile.setVerified(true);
        assertTrue(tile.isVerified());

        tile.setHazardTriggered(true);
        assertTrue(tile.isHazardTriggered());

        tile.setActualType(TileType.WALL);
        assertEquals(TileType.WALL, tile.getActualType());
        assertFalse(tile.isPassable());
        assertTrue(tile.blocksVision());
    }

    @Test
    @DisplayName("Tile equality and hashCode check value equality")
    void testEqualsAndHashCode() {
        Position pos = new Position(5, 5);
        Tile t1 = new Tile(pos, TileType.FLOOR);
        Tile t2 = new Tile(pos, TileType.FLOOR);

        assertEquals(t1, t2);
        assertEquals(t1.hashCode(), t2.hashCode());

        t2.setVerified(true);
        assertNotEquals(t1, t2);
    }
}
