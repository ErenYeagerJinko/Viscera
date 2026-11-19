package com.viscera.engine.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GameBoardTest {

    @Test
    @DisplayName("GameBoard manages Floor and entity registrations")
    void testEntityManagement() {
        Floor floor = new Floor(1, 36, 24);
        GameBoard board = new GameBoard(floor);

        assertEquals(floor, board.getCurrentFloor());
        assertTrue(board.getEntities().isEmpty());

        Parasite parasite = new Parasite(new Position(5, 5));
        GuardHost guard = new GuardHost(new Position(6, 6));

        board.addEntity(parasite);
        board.addEntity(guard);

        assertEquals(2, board.getEntities().size());
        assertTrue(board.isOccupied(new Position(5, 5)));
        assertTrue(board.isOccupied(new Position(6, 6)));
        assertFalse(board.isOccupied(new Position(0, 0)));

        assertTrue(board.getEntityAt(new Position(5, 5)).isPresent());
        assertEquals(parasite, board.getEntityAt(new Position(5, 5)).get());

        assertEquals(1, board.getEntitiesOfType(Parasite.class).size());
        assertEquals(1, board.getEntitiesOfType(GuardHost.class).size());

        board.removeEntity(parasite);
        assertEquals(1, board.getEntities().size());

        board.clearEntities();
        assertTrue(board.getEntities().isEmpty());
    }
}
