package com.viscera.engine.pattern.strategy;

import com.viscera.engine.model.BomberEnemy;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.Tile;
import com.viscera.engine.model.TileType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BomberBehaviorTest {

    private Floor floor;
    private GameBoard board;
    private BomberBehavior behavior;

    @BeforeEach
    void setUp() {
        floor = new Floor(1, 10, 10);
        for (int y = 0; y < 10; y++) {
            for (int x = 0; x < 10; x++) {
                floor.setTile(x, y, new Tile(new Position(x, y), TileType.FLOOR));
            }
        }
        board = new GameBoard(floor);
        behavior = new BomberBehavior();
    }

    @Test
    @DisplayName("Should pathfind toward player to close distance")
    void testPursuit() {
        BomberEnemy bomber = new BomberEnemy("b1", new Position(2, 2));
        board.addEntity(bomber);

        Position playerPos = new Position(6, 2);
        Position nextMove = behavior.decideNextMove(bomber, playerPos, board);

        // Steps closer to player
        assertEquals(new Position(3, 2), nextMove);
        assertFalse(bomber.isPrimed());
    }

    @Test
    @DisplayName("Should prime biological fuse when stepping into adjacency")
    void testPrimeOnAdjacency() {
        BomberEnemy bomber = new BomberEnemy("b1", new Position(2, 2));
        board.addEntity(bomber);

        Position playerPos = new Position(4, 2); // Distance = 2
        Position nextMove = behavior.decideNextMove(bomber, playerPos, board);

        // Moves to (3, 2), which is adjacent to (4, 2) -> primes fuse!
        assertEquals(new Position(3, 2), nextMove);
        assertTrue(bomber.isPrimed());
    }

    @Test
    @DisplayName("Should remain in place and stay primed when already adjacent")
    void testDetonationStationary() {
        BomberEnemy bomber = new BomberEnemy("b1", new Position(3, 2));
        board.addEntity(bomber);

        Position playerPos = new Position(4, 2); // Adjacent (distance = 1)
        Position nextMove = behavior.decideNextMove(bomber, playerPos, board);

        assertEquals(new Position(3, 2), nextMove);
        assertTrue(bomber.isPrimed());
    }
}
