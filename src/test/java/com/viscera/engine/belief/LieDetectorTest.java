package com.viscera.engine.belief;

import com.viscera.engine.model.GuardHost;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.RunState;
import com.viscera.engine.model.Tile;
import com.viscera.engine.model.TileType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LieDetectorTest {

    @Test
    @DisplayName("Should detect matching tile as truthful and mark as verified")
    void testTruthVerification() {
        LieDetector detector = new LieDetector();
        Position pos = new Position(5, 5);
        Tile actual = new Tile(pos, TileType.FLOOR);
        BeliefTile believed = new BeliefTile(pos, TileType.FLOOR, false);

        boolean lieCaught = detector.verifyTile(actual, believed);

        assertFalse(lieCaught);
        assertTrue(believed.isVerified());
        assertTrue(actual.isVerified());
        assertEquals(TileType.FLOOR, believed.getBelievedType());
    }

    @Test
    @DisplayName("Should expose lie, reconcile believed type, and increment host/run counters")
    void testLieExposedWithStateUpdates() {
        LieDetector detector = new LieDetector();
        Position pos = new Position(2, 2);
        Tile actualSpikes = new Tile(pos, TileType.SPIKES);
        BeliefTile deceptiveFloor = new BeliefTile(pos, TileType.FLOOR, true);

        GuardHost host = new GuardHost(pos);
        RunState runState = new RunState(100L);

        assertEquals(0, host.getCaughtLiesCount());
        assertFalse(host.isEjectUnlocked());
        assertEquals(0, runState.getTotalLiesCaught());

        // Lie 1
        boolean caught1 = detector.verifyTile(actualSpikes, deceptiveFloor, host, runState);
        assertTrue(caught1);
        assertTrue(deceptiveFloor.isVerified());
        assertEquals(TileType.SPIKES, deceptiveFloor.getBelievedType()); // Reconciled!
        assertEquals(1, host.getCaughtLiesCount());
        assertEquals(1, runState.getTotalLiesCaught());
        assertFalse(host.isEjectUnlocked());

        // Lie 2 (triggers eject unlock threshold >= 2)
        Tile actualWall = new Tile(new Position(3, 3), TileType.WALL);
        BeliefTile deceptivePath = new BeliefTile(new Position(3, 3), TileType.FLOOR, true);
        boolean caught2 = detector.verifyTile(actualWall, deceptivePath, host, runState);

        assertTrue(caught2);
        assertEquals(2, host.getCaughtLiesCount());
        assertEquals(2, runState.getTotalLiesCaught());
        assertTrue(host.isEjectUnlocked());
    }
}
