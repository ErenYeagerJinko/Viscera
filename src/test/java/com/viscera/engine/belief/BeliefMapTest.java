package com.viscera.engine.belief;

import com.viscera.engine.model.Position;
import com.viscera.engine.model.TileType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BeliefMapTest {

    @Test
    @DisplayName("Should initialize empty BeliefMap and allow storing/retrieving beliefs")
    void testBasicOperations() {
        BeliefMap map = new BeliefMap();
        assertEquals(0, map.size());

        Position p1 = new Position(2, 3);
        BeliefTile t1 = new BeliefTile(p1, TileType.FLOOR, false);
        map.putBelief(p1, t1);

        assertEquals(1, map.size());
        assertTrue(map.contains(p1));
        assertEquals(t1, map.getBelief(p1));
        assertNull(map.getBelief(new Position(99, 99)));
    }

    @Test
    @DisplayName("Should accurately report verification status")
    void testTileVerificationQuery() {
        BeliefMap map = new BeliefMap();
        Position p = new Position(1, 1);
        BeliefTile tile = new BeliefTile(p, TileType.WALL, false);
        map.putBelief(p, tile);

        assertFalse(map.isTileVerified(p));
        tile.setVerified(true);
        assertTrue(map.isTileVerified(p));
        assertFalse(map.isTileVerified(new Position(0, 0)));
    }

    @Test
    @DisplayName("Should correctly tally total lies and verified tiles")
    void testCounts() {
        BeliefMap map = new BeliefMap();
        Position p1 = new Position(0, 0);
        Position p2 = new Position(0, 1);
        Position p3 = new Position(0, 2);

        BeliefTile t1 = new BeliefTile(p1, TileType.FLOOR, true);  // lie, unverified
        BeliefTile t2 = new BeliefTile(p2, TileType.WALL, false);  // honest, unverified
        BeliefTile t3 = new BeliefTile(p3, TileType.SPIKES, true); // lie, verified
        t3.setVerified(true);

        map.putBelief(p1, t1);
        map.putBelief(p2, t2);
        map.putBelief(p3, t3);

        assertEquals(2, map.getLieCount());
        assertEquals(1, map.getVerifiedCount());
        assertEquals(3, map.getAllBeliefs().size());
    }
}
