package com.viscera.engine.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FloorTest {

    @Test
    @DisplayName("Floor initializes grid dimensions and empty tiles")
    void testFloorDimensions() {
        Floor floor = new Floor(1, 36, 24);

        assertEquals(1, floor.getFloorNumber());
        assertEquals(36, floor.getWidth());
        assertEquals(24, floor.getHeight());
        assertNotNull(floor.getTile(0, 0));
        assertEquals(TileType.EMPTY, floor.getTile(0, 0).getActualType());
    }

    @Test
    @DisplayName("inBounds validates coordinates correctly")
    void testInBounds() {
        Floor floor = new Floor(1, 36, 24);

        assertTrue(floor.inBounds(0, 0));
        assertTrue(floor.inBounds(35, 23));
        assertFalse(floor.inBounds(36, 24));
        assertFalse(floor.inBounds(-1, 0));
        assertFalse(floor.inBounds((Position) null));
    }

    @Test
    @DisplayName("setTile and getTile update and retrieve tiles correctly")
    void testTileOperations() {
        Floor floor = new Floor(1, 36, 24);
        Position pos = new Position(10, 15);
        Tile newTile = new Tile(pos, TileType.FLOOR);

        floor.setTile(pos, newTile);
        assertEquals(newTile, floor.getTile(pos));
        assertNull(floor.getTile(100, 100));
    }

    @Test
    @DisplayName("Floor manages sections, start, exit, and par turns")
    void testFloorMetadata() {
        Floor floor = new Floor(1, 36, 24);
        Section s1 = new Section(0, 0, 0, 18, 24, 5.0f);
        floor.addSection(s1);

        assertEquals(1, floor.getSections().size());
        assertTrue(floor.getSectionForPosition(new Position(5, 5)).isPresent());
        assertFalse(floor.getSectionForPosition(new Position(20, 5)).isPresent());

        Position start = new Position(2, 2);
        Position exit = new Position(34, 22);
        floor.setStartPosition(start);
        floor.setExitPosition(exit);
        floor.setParTurns(45);

        assertEquals(start, floor.getStartPosition());
        assertEquals(exit, floor.getExitPosition());
        assertEquals(45, floor.getParTurns());
    }
}
