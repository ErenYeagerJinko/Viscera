package com.viscera.engine.pattern.strategy;

import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.HunterEnemy;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.Tile;
import com.viscera.engine.model.TileType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HunterBehaviorTest {

    private Floor floor;
    private GameBoard board;
    private HunterBehavior behavior;

    @BeforeEach
    void setUp() {
        floor = new Floor(1, 12, 12);
        for (int y = 0; y < 12; y++) {
            for (int x = 0; x < 12; x++) {
                floor.setTile(x, y, new Tile(new Position(x, y), TileType.FLOOR));
            }
        }
        board = new GameBoard(floor);
        behavior = new HunterBehavior();
    }

    @Test
    @DisplayName("Should pathfind toward player using A* when within detection radius")
    void testAStarPursuit() {
        HunterEnemy hunter = new HunterEnemy("h1", new Position(2, 2));
        board.addEntity(hunter);

        Position playerPos = new Position(5, 2); // Distance = 3 (within radius 6)
        Position nextStep = behavior.decideNextMove(hunter, playerPos, board);

        assertEquals(new Position(3, 2), nextStep);
        assertTrue(hunter.isAlerted());
        assertEquals(playerPos, hunter.getLastKnownPlayerPosition());
    }

    @Test
    @DisplayName("Should pathfind around solid wall obstacle toward target")
    void testNavigateAroundObstacle() {
        // Place wall right in front of hunter at (3, 2)
        floor.setTile(3, 2, new Tile(new Position(3, 2), TileType.WALL));

        HunterEnemy hunter = new HunterEnemy("h1", new Position(2, 2));
        board.addEntity(hunter);

        Position playerPos = new Position(4, 2);
        Position nextStep = behavior.decideNextMove(hunter, playerPos, board);

        // A* should divert vertically around wall (e.g. to (2, 3) or (2, 1))
        assertNotEquals(new Position(3, 2), nextStep);
        assertTrue(nextStep.equals(new Position(2, 3)) || nextStep.equals(new Position(2, 1)));
    }

    @Test
    @DisplayName("Should continue tracking cached last known position when player moves out of range")
    void testPursueLastKnownPosition() {
        HunterEnemy hunter = new HunterEnemy("h1", new Position(2, 2));
        board.addEntity(hunter);

        Position lastKnown = new Position(4, 2);
        hunter.setLastKnownPlayerPosition(lastKnown);

        // Player is currently beyond detection range
        Position distantPlayer = new Position(11, 11);
        Position nextStep = behavior.decideNextMove(hunter, distantPlayer, board);

        // Still steps toward cached last known location
        assertEquals(new Position(3, 2), nextStep);
    }
}
