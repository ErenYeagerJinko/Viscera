package com.viscera.engine.pattern.strategy;

import com.viscera.engine.model.CrawlerEnemy;
import com.viscera.engine.model.Direction;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.Tile;
import com.viscera.engine.model.TileType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CrawlerBehaviorTest {

    private Floor floor;
    private GameBoard board;
    private CrawlerBehavior behavior;

    @BeforeEach
    void setUp() {
        floor = new Floor(1, 10, 10);
        for (int y = 0; y < 10; y++) {
            for (int x = 0; x < 10; x++) {
                floor.setTile(x, y, new Tile(new Position(x, y), TileType.FLOOR));
            }
        }
        board = new GameBoard(floor);
        behavior = new CrawlerBehavior();
    }

    @Test
    @DisplayName("Should advance linearly along corridor during unalerted patrol")
    void testLinearPatrol() {
        CrawlerEnemy crawler = new CrawlerEnemy("c1", new Position(2, 2), Direction.RIGHT);
        board.addEntity(crawler);

        Position distantPlayer = new Position(9, 9); // Beyond detection radius (3)
        Position nextMove = behavior.decideNextMove(crawler, distantPlayer, board);

        assertEquals(new Position(3, 2), nextMove);
    }

    @Test
    @DisplayName("Should reverse patrol direction upon hitting boundary or wall")
    void testWallBounce() {
        // Place wall right in front of crawler at (3, 2)
        floor.setTile(3, 2, new Tile(new Position(3, 2), TileType.WALL));

        CrawlerEnemy crawler = new CrawlerEnemy("c1", new Position(2, 2), Direction.RIGHT);
        board.addEntity(crawler);

        Position distantPlayer = new Position(9, 9);
        Position nextMove = behavior.decideNextMove(crawler, distantPlayer, board);

        // Crawler reverses to Direction.LEFT and steps to (1, 2)
        assertEquals(Direction.LEFT, crawler.getPatrolDirection());
        assertEquals(new Position(1, 2), nextMove);
    }

    @Test
    @DisplayName("Should pursue player when spotted within detection radius")
    void testPursuePlayer() {
        CrawlerEnemy crawler = new CrawlerEnemy("c1", new Position(3, 3), Direction.RIGHT);
        board.addEntity(crawler);

        Position playerPos = new Position(3, 5); // Distance = 2 (within radius 3)
        Position nextMove = behavior.decideNextMove(crawler, playerPos, board);

        // Steps south toward player
        assertEquals(new Position(3, 4), nextMove);
        assertTrue(crawler.isAlerted());
    }
}
