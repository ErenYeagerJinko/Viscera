package com.viscera.engine.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PositionTest {

    @Test
    @DisplayName("Position getters return correct coordinates")
    void testGetters() {
        Position pos = new Position(5, 10);
        assertEquals(5, pos.getX());
        assertEquals(10, pos.getY());
    }

    @Test
    @DisplayName("add(Direction) correctly offsets coordinates")
    void testAddDirection() {
        Position start = new Position(5, 5);
        assertEquals(new Position(5, 4), start.add(Direction.UP));
        assertEquals(new Position(5, 6), start.add(Direction.DOWN));
        assertEquals(new Position(4, 5), start.add(Direction.LEFT));
        assertEquals(new Position(6, 5), start.add(Direction.RIGHT));
        assertEquals(start, start.add(Direction.NONE));
        assertEquals(start, start.add((Direction) null));
    }

    @Test
    @DisplayName("add(dx, dy) correctly offsets coordinates")
    void testAddOffsets() {
        Position pos = new Position(2, 3);
        Position shifted = pos.add(3, -2);
        assertEquals(5, shifted.getX());
        assertEquals(1, shifted.getY());
    }

    @Test
    @DisplayName("manhattanDistance computes absolute delta correctly")
    void testManhattanDistance() {
        Position a = new Position(2, 3);
        Position b = new Position(6, 8);
        assertEquals(9, a.manhattanDistance(b));
        assertEquals(9, b.manhattanDistance(a));
        assertEquals(0, a.manhattanDistance(a));
        assertEquals(0, a.manhattanDistance(null));
    }

    @Test
    @DisplayName("equals and hashCode conform to value equality")
    void testEqualsAndHashCode() {
        Position a = new Position(4, 7);
        Position b = new Position(4, 7);
        Position c = new Position(5, 7);

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, c);
        assertNotEquals(null, a);
    }

    @Test
    @DisplayName("toString() formats coordinates as (x, y)")
    void testToString() {
        Position pos = new Position(3, 8);
        assertEquals("(3, 8)", pos.toString());
    }
}
