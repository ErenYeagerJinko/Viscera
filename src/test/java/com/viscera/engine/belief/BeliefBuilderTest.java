package com.viscera.engine.belief;

import com.viscera.engine.generation.FloorGenerator;
import com.viscera.engine.generation.SeededRandom;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GuardHost;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.TileType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BeliefBuilderTest {

    @Test
    @DisplayName("Should construct a complete belief map spanning all floor coordinates")
    void testConstructBeliefMap() {
        FloorGenerator floorGen = new FloorGenerator(12345L);
        Floor floor = floorGen.generateFloor(1);
        GuardHost host = new GuardHost(floor.getStartPosition());

        BeliefBuilder builder = new BeliefBuilder(new SeededRandom(54321L));
        BeliefMap beliefMap = builder.constructBeliefMap(floor, host);

        assertNotNull(beliefMap);
        assertEquals(floor.getWidth() * floor.getHeight(), beliefMap.size());

        // Exit door must never be lied about
        Position exitPos = floor.getExitPosition();
        BeliefTile exitBelief = beliefMap.getBelief(exitPos);
        assertNotNull(exitBelief);
        assertFalse(exitBelief.isLie());
        assertEquals(TileType.EXIT_DOOR, exitBelief.getBelievedType());
    }

    @Test
    @DisplayName("Should substitute plausible deceptive tile types on accuracy failure")
    void testDeceptiveTileGeneration() {
        BeliefBuilder builder = new BeliefBuilder(new SeededRandom(42L));

        // Spikes and toxic vents should mask as floor
        assertEquals(TileType.FLOOR, builder.generateDeceptiveTileType(TileType.SPIKES));
        assertEquals(TileType.FLOOR, builder.generateDeceptiveTileType(TileType.POISON_VENT));
        assertEquals(TileType.FLOOR, builder.generateDeceptiveTileType(TileType.DEEP_WATER));

        // Wall masks as floor (phantom hallway)
        assertEquals(TileType.FLOOR, builder.generateDeceptiveTileType(TileType.WALL));

        // Floor masks as Wall or Spikes (never same as floor)
        TileType falseFloorType = builder.generateDeceptiveTileType(TileType.FLOOR);
        assertNotEquals(TileType.FLOOR, falseFloorType);
    }
}
