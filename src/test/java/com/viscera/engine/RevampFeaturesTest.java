package com.viscera.engine;

import com.viscera.engine.generation.FloorGenerator;
import com.viscera.engine.model.*;
import com.viscera.engine.pattern.command.UseAbilityCommand;
import com.viscera.engine.pattern.strategy.HydroBlastAbility;
import com.viscera.engine.pattern.strategy.PhaseAbility;
import com.viscera.engine.pattern.strategy.SeismicSlamAbility;
import com.viscera.engine.turn.TurnEngine;
import com.viscera.engine.turn.TurnResult;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RevampFeaturesTest {

    @Test
    void newHostsHaveCorrectStatsKnowledgeAndCooldowns() {
        DiverHost diver = new DiverHost(new Position(1, 1));
        assertEquals(56, diver.getMaxHp());
        assertEquals(3, diver.getAbilityCooldown());
        assertEquals(0.90f, diver.getBeliefAccuracy(), 0.001f);
        assertTrue(diver.isWaterwalk());

        GhostHost ghost = new GhostHost(new Position(1, 1));
        assertEquals(32, ghost.getMaxHp());
        assertEquals(4, ghost.getAbilityCooldown());
        assertEquals(0.85f, ghost.getBeliefAccuracy(), 0.001f);

        MinerHost miner = new MinerHost(new Position(1, 1));
        assertEquals(52, miner.getMaxHp());
        assertEquals(3, miner.getAbilityCooldown());
        assertEquals(0.81f, miner.getBeliefAccuracy(), 0.001f);
    }

    @Test
    void diverWaterwalkBypassesDeepWaterAndHydroBlastHitsWithinRange3() {
        Floor floor = new Floor(3, 10, 10);
        for (int y = 0; y < 10; y++) {
            for (int x = 0; x < 10; x++) {
                floor.setTile(x, y, new Tile(new Position(x, y), TileType.FLOOR));
            }
        }
        GameBoard board = new GameBoard(floor);
        DiverHost diver = new DiverHost(new Position(2, 2));
        new DeepWaterHazard(new Position(2, 2)).onEntityStep(diver);
        assertEquals(56, diver.getCurrentHp());

        LeechEnemy leech = new LeechEnemy(new Position(4, 2));
        board.addEntity(leech);
        new HydroBlastAbility().execute(board, null, diver);
        assertEquals(LeechEnemy.BASE_HP - HydroBlastAbility.DAMAGE, leech.getCurrentHp());
        assertEquals(new Position(5, 2), leech.getPosition());
        assertFalse(diver.isAbilityReady());
    }

    @Test
    void ghostPhaseAllowsPhasingWallAndEvadingAttack() {
        Floor floor = new Floor(4, 10, 10);
        for (int y = 0; y < 10; y++) {
            for (int x = 0; x < 10; x++) {
                floor.setTile(x, y, new Tile(new Position(x, y), TileType.FLOOR));
            }
        }
        floor.setTile(3, 2, new Tile(new Position(3, 2), TileType.WALL));
        floor.setStartPosition(new Position(2, 2));
        floor.setExitPosition(new Position(8, 8));

        GameBoard board = new GameBoard(floor);
        Parasite parasite = new Parasite("p1", new Position(2, 2));
        GhostHost ghost = new GhostHost("g1", new Position(2, 2), 0);
        board.addEntity(parasite);
        board.addEntity(ghost);
        parasite.possess(ghost);

        new PhaseAbility().execute(board, parasite, ghost);
        assertEquals(3, ghost.getPhaseCharges());

        TurnEngine engine = new TurnEngine(board, new RunState(1L));
        TurnResult res = engine.executeMove(Direction.RIGHT);
        assertTrue(res.isTurnSuccessful());
        assertEquals(new Position(3, 2), ghost.getPosition());
        assertEquals(2, ghost.getPhaseCharges());
    }

    @Test
    void minerSeismicSlamDamagesSurrounding3x3Enemies() {
        Floor floor = new Floor(2, 10, 10);
        for (int y = 0; y < 10; y++) {
            for (int x = 0; x < 10; x++) {
                floor.setTile(x, y, new Tile(new Position(x, y), TileType.FLOOR));
            }
        }
        GameBoard board = new GameBoard(floor);
        MinerHost miner = new MinerHost(new Position(5, 5));
        TankEnemy tank = new TankEnemy(new Position(6, 6));
        SpitterEnemy far = new SpitterEnemy(new Position(8, 5));
        board.addEntity(tank);
        board.addEntity(far);

        new SeismicSlamAbility().execute(board, null, miner);
        assertEquals(TankEnemy.BASE_HP - SeismicSlamAbility.DAMAGE, tank.getCurrentHp());
        assertEquals(SpitterEnemy.BASE_HP, far.getCurrentHp());
    }

    @Test
    void floorThemesAndEnemyRangesMatchSpec() {
        assertEquals("hospital", Floor.defaultThemeForFloor(1));
        assertEquals("factory", Floor.defaultThemeForFloor(2));
        assertEquals("forest", Floor.defaultThemeForFloor(3));
        assertEquals("monster_home", Floor.defaultThemeForFloor(4));
        assertEquals("boss_floor", Floor.defaultThemeForFloor(5));

        assertEquals(3, new LeechEnemy(new Position(0, 0)).getAttackRange());
        assertEquals(7, new WardenBossEnemy(new Position(0, 0)).getAttackRange());

        Floor f5 = new FloorGenerator(42L).generateFloor(5);
        assertEquals("boss_floor", f5.getTheme());
    }
}
