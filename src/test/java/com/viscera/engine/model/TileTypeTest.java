package com.viscera.engine.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TileTypeTest {

    @Test
    @DisplayName("TileType passability matches game rules")
    void testPassability() {
        assertFalse(TileType.EMPTY.isPassable());
        assertTrue(TileType.FLOOR.isPassable());
        assertFalse(TileType.WALL.isPassable());
        assertTrue(TileType.EXIT_DOOR.isPassable());
        assertTrue(TileType.SPIKES.isPassable());
        assertTrue(TileType.POISON_VENT.isPassable());
        assertTrue(TileType.DEEP_WATER.isPassable());
    }

    @Test
    @DisplayName("TileType vision blocking matches game rules")
    void testVisionBlocking() {
        assertFalse(TileType.EMPTY.isBlocksVision());
        assertFalse(TileType.FLOOR.isBlocksVision());
        assertTrue(TileType.WALL.isBlocksVision());
        assertFalse(TileType.EXIT_DOOR.isBlocksVision());
        assertFalse(TileType.SPIKES.isBlocksVision());
        assertFalse(TileType.POISON_VENT.isBlocksVision());
        assertFalse(TileType.DEEP_WATER.isBlocksVision());
    }

    @Test
    @DisplayName("TileType hazard identification matches game rules")
    void testHazardFlag() {
        assertFalse(TileType.EMPTY.isHazard());
        assertFalse(TileType.FLOOR.isHazard());
        assertFalse(TileType.WALL.isHazard());
        assertFalse(TileType.EXIT_DOOR.isHazard());
        assertTrue(TileType.SPIKES.isHazard());
        assertTrue(TileType.POISON_VENT.isHazard());
        assertTrue(TileType.DEEP_WATER.isHazard());
    }
}
