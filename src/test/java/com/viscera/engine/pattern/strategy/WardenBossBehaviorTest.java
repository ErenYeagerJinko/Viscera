package com.viscera.engine.pattern.strategy;

import com.viscera.engine.model.CrawlerEnemy;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.Tile;
import com.viscera.engine.model.TileType;
import com.viscera.engine.model.WardenBossEnemy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WardenBossBehaviorTest {

    private Floor floor;
    private GameBoard board;
    private WardenBossBehavior behavior;

    @BeforeEach
    void setUp() {
        floor = new Floor(6, 15, 15);
        for (int y = 0; y < 15; y++) {
            for (int x = 0; x < 15; x++) {
                floor.setTile(x, y, new Tile(new Position(x, y), TileType.FLOOR));
            }
        }
        board = new GameBoard(floor);
        behavior = new WardenBossBehavior();
    }

    @Test
    @DisplayName("Should summon crawler add in Phase 1 when timer reaches zero")
    void testPhase1AddSummon() {
        WardenBossEnemy warden = new WardenBossEnemy("boss", new Position(5, 5));
        board.addEntity(warden);
        warden.setTurnsUntilAddSpawn(1); // Next tick triggers spawn

        Position playerPos = new Position(10, 5);
        behavior.decideNextMove(warden, playerPos, board);

        // Verify minion was added to the board
        List<CrawlerEnemy> adds = board.getEntitiesOfType(CrawlerEnemy.class);
        assertFalse(adds.isEmpty());
        assertEquals(WardenBossEnemy.ADD_SPAWN_INTERVAL, warden.getTurnsUntilAddSpawn());
    }

    @Test
    @DisplayName("Should cast 3x3 suppression zones centered on player in Phase 2")
    void testPhase2SuppressionZones() {
        WardenBossEnemy warden = new WardenBossEnemy("boss", new Position(5, 5));
        warden.takeDamage(45); // Drops to 75 HP -> triggers Phase 2
        board.addEntity(warden);

        assertEquals(2, warden.getCurrentPhase());

        Position playerPos = new Position(8, 8);
        behavior.decideNextMove(warden, playerPos, board);

        List<Position> zones = warden.getSuppressionZones();
        assertEquals(9, zones.size());
        assertTrue(zones.contains(new Position(7, 7)));
        assertTrue(zones.contains(new Position(8, 8)));
        assertTrue(zones.contains(new Position(9, 9)));
    }

    @Test
    @DisplayName("Should telegraph strike when stepping into adjacency in Phase 3")
    void testPhase3AdjacencyTelegraph() {
        WardenBossEnemy warden = new WardenBossEnemy("boss", new Position(5, 5));
        warden.takeDamage(85); // Drops to 35 HP -> triggers Phase 3
        board.addEntity(warden);

        assertEquals(3, warden.getCurrentPhase());

        Position playerPos = new Position(6, 5); // Adjacent
        behavior.decideNextMove(warden, playerPos, board);

        assertEquals(playerPos, warden.getTelegraphedAttackTile());
    }
}
