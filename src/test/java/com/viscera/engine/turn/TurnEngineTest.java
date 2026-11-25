package com.viscera.engine.turn;

import com.viscera.engine.belief.BeliefMap;
import com.viscera.engine.model.CrawlerEnemy;
import com.viscera.engine.model.Direction;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.GuardHost;
import com.viscera.engine.model.MedicHost;
import com.viscera.engine.model.Parasite;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.RunState;
import com.viscera.engine.model.SpikeHazard;
import com.viscera.engine.model.Tile;
import com.viscera.engine.model.TileType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TurnEngineTest {

    private GameBoard board;
    private Floor floor;
    private RunState runState;
    private Parasite parasite;
    private TurnEngine engine;

    @BeforeEach
    void setUp() {
        floor = new Floor(1, 10, 10);
        for (int y = 0; y < 10; y++) {
            for (int x = 0; x < 10; x++) {
                floor.setTile(x, y, new Tile(new Position(x, y), TileType.FLOOR));
            }
        }
        // Place wall at (5, 5) and exit at (8, 8)
        floor.setTile(5, 5, new Tile(new Position(5, 5), TileType.WALL));
        floor.setTile(8, 8, new Tile(new Position(8, 8), TileType.EXIT_DOOR));

        board = new GameBoard(floor);
        runState = new RunState(42L);

        parasite = new Parasite(new Position(1, 1));
        board.addEntity(parasite);

        engine = new TurnEngine(board, runState);
    }

    @Test
    @DisplayName("Should successfully move player into open floor and advance turn count")
    void testValidMove() {
        assertEquals(0, runState.getTurnCount());
        Position initialPos = parasite.getPosition();

        TurnResult result = engine.executeMove(Direction.RIGHT);

        assertTrue(result.isTurnSuccessful());
        assertEquals(new Position(2, 1), parasite.getPosition());
        assertEquals(1, runState.getTurnCount());
    }

    @Test
    @DisplayName("Should reject movement into impassable wall without consuming turns")
    void testBlockedByWall() {
        parasite.setPosition(new Position(4, 5)); // Adjacent to wall at (5, 5)

        TurnResult result = engine.executeMove(Direction.RIGHT);

        assertFalse(result.isTurnSuccessful());
        assertEquals(new Position(4, 5), parasite.getPosition());
        assertEquals(0, runState.getTurnCount());
    }

    @Test
    @DisplayName("Should trigger hazard damage when moving onto spike trap")
    void testStepOnHazard() {
        SpikeHazard spikes = new SpikeHazard(new Position(2, 1));
        board.addEntity(spikes);

        GuardHost host = new GuardHost(new Position(1, 1));
        board.addEntity(host);
        parasite.possess(host);

        int initialHp = host.getCurrentHp();
        TurnResult result = engine.executeMove(Direction.RIGHT);

        assertTrue(result.isTurnSuccessful());
        assertTrue(result.getDamageDealtToPlayer() >= spikes.getDamageOnContact());
        assertTrue(host.getCurrentHp() < initialHp);
    }

    @Test
    @DisplayName("Should attack enemy when moving into its occupied tile")
    void testAttackEnemy() {
        CrawlerEnemy crawler = new CrawlerEnemy(new Position(2, 1)); // 10 HP
        board.addEntity(crawler);

        TurnResult result = engine.executeMove(Direction.RIGHT);

        assertTrue(result.isTurnSuccessful());
        assertTrue(crawler.getCurrentHp() < 10);
        // Parasite does not displace into enemy tile during combat strike
        assertEquals(new Position(1, 1), parasite.getPosition());
    }

    @Test
    @DisplayName("Should complete floor upon stepping onto exit door")
    void testFloorCompletion() {
        parasite.setPosition(new Position(7, 8)); // Adjacent to exit (8, 8)

        TurnResult result = engine.executeMove(Direction.RIGHT);

        assertTrue(result.isTurnSuccessful());
        assertTrue(result.isFloorCompleted());
    }

    @Test
    @DisplayName("When a host walks into another host, he transforms into that host")
    void testHostTransformsIntoAnotherHost() {
        // Parasite starts in Guard at (1, 1)
        GuardHost guard = new GuardHost(new Position(1, 1));
        board.addEntity(guard);
        parasite.possess(guard);
        assertEquals("Guard", parasite.getCurrentHost().getName());

        // Medic host placed at (2, 1)
        MedicHost medic = new MedicHost(new Position(2, 1));
        board.addEntity(medic);

        // Guard walks into Medic
        TurnResult result = engine.executeMove(Direction.RIGHT);

        assertTrue(result.isTurnSuccessful());
        assertEquals("Medic", parasite.getCurrentHost().getName(), "Player should transform into Medic");
        assertEquals(new Position(2, 1), parasite.getPosition());
        assertEquals(new Position(2, 1), parasite.getCurrentHost().getPosition());
        // Previous Guard remains on board at (1, 1)
        assertEquals(new Position(1, 1), guard.getPosition());
    }

    @Test
    @DisplayName("Same host jumping in same host resets stats like health like first possession")
    void testSameHostJumpingResetsStatsLikeHealth() {
        // Parasite in Guard at (1, 1) with reduced HP
        GuardHost guard1 = new GuardHost("guard1", new Position(1, 1));
        board.addEntity(guard1);
        parasite.possess(guard1);
        guard1.takeDamage(15); // Damaged down to 14 HP
        assertTrue(guard1.getCurrentHp() < 20);

        // Second Guard placed at (2, 1)
        GuardHost guard2 = new GuardHost("guard2", new Position(2, 1));
        board.addEntity(guard2);

        // Guard 1 walks into Guard 2
        TurnResult result = engine.executeMove(Direction.RIGHT);

        assertTrue(result.isTurnSuccessful());
        assertEquals("Guard", parasite.getCurrentHost().getName());
        assertEquals(guard2.getId(), parasite.getCurrentHost().getId());
        // Health should be reset to fresh first possession (maxHp - 1), then turn drain (-1) applies
        assertEquals(GuardHost.BASE_HP - 1 - GuardHost.LIFE_DRAIN_PER_TURN, parasite.getCurrentHost().getCurrentHp());
    }
}
