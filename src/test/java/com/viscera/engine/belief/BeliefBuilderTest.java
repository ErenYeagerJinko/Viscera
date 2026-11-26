package com.viscera.engine.belief;

import com.viscera.engine.generation.FloorGenerator;
import com.viscera.engine.generation.SeededRandom;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GuardHost;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.Section;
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

    @Test
    @DisplayName("Should enforce at least 25% deceptive tiles on floor 1 scaling up to 45% on floor 6")
    void testDeceptiveRatePerSection() {
        long[] seeds = {0x5EEDL, 42L, 777L, 12345L};

        for (long seed : seeds) {
            FloorGenerator floorGen = new FloorGenerator(seed);
            Floor floor = floorGen.generateFloor(1);
            GuardHost host = new GuardHost(floor.getStartPosition());

            BeliefBuilder builder = new BeliefBuilder(new SeededRandom(seed));
            BeliefMap beliefMap = builder.constructBeliefMap(floor, host);

            for (Section sec : floor.getSections()) {
                int totalCandidates = 0;
                int liesInSection = 0;
                for (int y = sec.getStartY() + 1; y < sec.getEndY() - 1; y++) {
                    for (int x = sec.getStartX() + 1; x < sec.getEndX() - 1; x++) {
                        Position pos = new Position(x, y);
                        if (pos.equals(floor.getStartPosition()) || pos.equals(floor.getExitPosition())) continue;
                        if (floor.getTile(pos) != null && floor.getTile(pos).getActualType() != TileType.EXIT_DOOR) {
                            totalCandidates++;
                            BeliefTile bTile = beliefMap.getBelief(pos);
                            if (bTile != null && bTile.isLie()) {
                                liesInSection++;
                            }
                        }
                    }
                }
                float rate = (float) liesInSection / totalCandidates;
                assertTrue(rate >= 0.20f && rate <= 0.35f,
                        "Section " + sec.getSectionIndex() + " deceptiveness rate should be ~25% on floor 1, but was: " + rate);
            }
        }

        // Verify Floor 6 deceptiveness scales up to ~45%
        FloorGenerator floorGen6 = new FloorGenerator(42L);
        Floor floor6 = floorGen6.generateFloor(6);
        GuardHost host6 = new GuardHost(floor6.getStartPosition());
        BeliefBuilder builder6 = new BeliefBuilder(new SeededRandom(42L));
        BeliefMap beliefMap6 = builder6.constructBeliefMap(floor6, host6);

        int totalFloor6 = 0;
        int liesFloor6 = 0;
        for (Section sec : floor6.getSections()) {
            for (int y = sec.getStartY() + 1; y < sec.getEndY() - 1; y++) {
                for (int x = sec.getStartX() + 1; x < sec.getEndX() - 1; x++) {
                    Position pos = new Position(x, y);
                    if (pos.equals(floor6.getStartPosition()) || pos.equals(floor6.getExitPosition())) continue;
                    if (floor6.getTile(pos) != null && floor6.getTile(pos).getActualType() != TileType.EXIT_DOOR) {
                        totalFloor6++;
                        BeliefTile bTile = beliefMap6.getBelief(pos);
                        if (bTile != null && bTile.isLie()) {
                            liesFloor6++;
                        }
                    }
                }
            }
        }
        float rateFloor6 = (float) liesFloor6 / totalFloor6;
        assertTrue(rateFloor6 >= 0.40f && rateFloor6 <= 0.50f,
                "Floor 6 deceptiveness rate should scale up to ~45%, but was: " + rateFloor6);
    }
}
