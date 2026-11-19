package com.viscera.engine.pattern.strategy;

import com.viscera.engine.model.Direction;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.SentryEnemy;
import com.viscera.engine.model.Tile;
import com.viscera.engine.model.TileType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SentryBehaviorTest {

    private Floor floor;
    private GameBoard board;
    private SentryBehavior behavior;

    @BeforeEach
    void setUp() {
        floor = new Floor(1, 10, 10);
        for (int y = 0; y < 10; y++) {
            for (int x = 0; x < 10; x++) {
                floor.setTile(x, y, new Tile(new Position(x, y), TileType.FLOOR));
            }
        }
        board = new GameBoard(floor);
        behavior = new SentryBehavior();
    }

    @Test
    @DisplayName("Should detect player along line of sight, charge beam, and telegraph attack")
    void testDetectAndChargeBeam() {
        // Sentry at (5, 5) facing UP
        SentryEnemy sentry = new SentryEnemy("s1", new Position(5, 5), Direction.UP);
        board.addEntity(sentry);

        // Player at (5, 2) directly above sentry within 5 tiles
        Position playerPos = new Position(5, 2);
        Position move = behavior.decideNextMove(sentry, playerPos, board);

        // Sentry remains stationary while charging
        assertEquals(new Position(5, 5), move);
        assertTrue(sentry.isBeamCharged());
        assertEquals(playerPos, sentry.getTelegraphedAttackTile());
    }

    @Test
    @DisplayName("Should rotate clockwise when no player is in sight")
    void testRotateClockwise() {
        SentryEnemy sentry = new SentryEnemy("s1", new Position(5, 5), Direction.UP);
        board.addEntity(sentry);

        Position distantPlayer = new Position(9, 9);
        behavior.decideNextMove(sentry, distantPlayer, board);

        // Rotates UP -> RIGHT
        assertEquals(Direction.RIGHT, sentry.getFacingDirection());
        assertFalse(sentry.isBeamCharged());
    }

    @Test
    @DisplayName("Should not detect player if line of sight is obstructed by wall")
    void testWallObstruction() {
        // Place wall between sentry (5, 5) and player (5, 2)
        floor.setTile(5, 3, new Tile(new Position(5, 3), TileType.WALL));

        SentryEnemy sentry = new SentryEnemy("s1", new Position(5, 5), Direction.UP);
        board.addEntity(sentry);

        Position playerPos = new Position(5, 2);
        behavior.decideNextMove(sentry, playerPos, board);

        // Blocked by wall: rotates instead of charging
        assertEquals(Direction.RIGHT, sentry.getFacingDirection());
        assertFalse(sentry.isBeamCharged());
    }
}
