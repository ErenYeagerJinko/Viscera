package com.viscera.engine.belief;

import com.viscera.engine.generation.FloorGenerator;
import com.viscera.engine.generation.SeededRandom;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GuardHost;
import com.viscera.engine.model.ScoutHost;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.Section;
import com.viscera.engine.model.TileType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BeliefBuilderTest {

    @Test
    @DisplayName("A host remembers its home section fully and less of the others (GDD D.3)")
    void testCoverageByRegion() {
        FloorGenerator floorGen = new FloorGenerator(12345L);
        Floor floor = floorGen.generateFloor(1);
        ScoutHost host = new ScoutHost(floor.getStartPosition());

        BeliefMap beliefMap = new BeliefBuilder(new SeededRandom(54321L)).constructBeliefMap(floor, host);

        int home = host.getHomeSectionIndex();
        int remembered = 0;
        int far = 0;
        int farRemembered = 0;
        for (int y = 1; y < floor.getHeight() - 1; y++) {
            for (int x = 1; x < floor.getWidth() - 1; x++) {
                Position p = new Position(x, y);
                int section = floor.getSectionForPosition(p).map(Section::getSectionIndex).orElse(home);
                boolean known = beliefMap.getBelief(p) != null;
                if (section == home) {
                    assertTrue(known, "the home section is fully remembered: " + p);
                }
                if (Math.abs(section - home) >= 2) {
                    far++;
                    if (known) {
                        farRemembered++;
                    }
                }
                if (known) {
                    remembered++;
                }
            }
        }
        assertTrue(remembered < (floor.getWidth() - 2) * (floor.getHeight() - 2), "some tiles are unknown");
        if (far > 0) {
            double share = (double) farRemembered / far;
            assertTrue(share > 0.35 && share < 0.75, "a Scout remembers about 55 % of far sections: " + share);
        }
        BeliefTile exit = beliefMap.getBelief(floor.getExitPosition());
        assertNotNull(exit, "the exit is always remembered");
    }

    @Test
    @DisplayName("The same seed always gives the same memory")
    void testDeterministic() {
        Floor floor = new FloorGenerator(777L).generateFloor(2);
        BeliefMap a = new BeliefBuilder(new SeededRandom(9L)).constructBeliefMap(floor, new GuardHost(floor.getStartPosition()));
        BeliefMap b = new BeliefBuilder(new SeededRandom(9L)).constructBeliefMap(floor, new GuardHost(floor.getStartPosition()));
        assertEquals(a.size(), b.size());
        for (BeliefTile t : a.getAllBeliefs()) {
            assertEquals(t.getBelievedType(), b.getBelief(t.getPosition()).getBelievedType(), t.toString());
        }
    }

    @Test
    @DisplayName("Lies are plausible: never deep inside rock, never at the start, and a way out always shows")
    void testLiesArePlausibleAndAWayStaysOpen() {
        for (long seed : new long[]{0x5EEDL, 42L, 777L, 12345L}) {
            Floor floor = new FloorGenerator(seed).generateFloor(1);
            BeliefMap map = new BeliefBuilder(new SeededRandom(seed)).constructBeliefMap(floor, new GuardHost(floor.getStartPosition()));
            int lies = 0;
            for (BeliefTile t : map.getAllBeliefs()) {
                if (t.isLie()) {
                    lies++;
                    assertTrue(BeliefBuilder.canLie(floor, t.getPosition()), "implausible lie at " + t.getPosition());
                    assertFalse(t.getPosition().equals(floor.getStartPosition()));
                }
            }
            assertTrue(lies > 0, "a Guard misremembers something");
            assertTrue(BeliefBuilder.believedPath(floor, map, floor.getStartPosition(), floor.getExitPosition()),
                    "seed " + seed + ": the memory must show some way to the exit");
        }
    }

    @Test
    @DisplayName("A forgetful Guard is wrong more often than a sharp Scout (GDD 4.1)")
    void testAccuracyDependsOnTheHost() {
        double guard = 0;
        double scout = 0;
        for (long seed = 1; seed <= 10; seed++) {
            Floor floor = new FloorGenerator(seed).generateFloor(1);
            guard += lieRate(new BeliefBuilder(new SeededRandom(seed)).constructBeliefMap(floor, new GuardHost(floor.getStartPosition())), floor);
            scout += lieRate(new BeliefBuilder(new SeededRandom(seed)).constructBeliefMap(floor, new ScoutHost(floor.getStartPosition())), floor);
        }
        assertTrue(guard > scout * 1.5, "share of wrong memories: guard " + guard / 10 + " vs scout " + scout / 10);
    }

    /** Wrong memories among the remembered tiles that could be misremembered. */
    private static double lieRate(BeliefMap map, Floor floor) {
        int lies = 0;
        int possible = 0;
        for (BeliefTile t : map.getAllBeliefs()) {
            if (BeliefBuilder.canLie(floor, t.getPosition())) {
                possible++;
                if (t.isLie()) {
                    lies++;
                }
            }
        }
        return possible == 0 ? 0 : (double) lies / possible;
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
