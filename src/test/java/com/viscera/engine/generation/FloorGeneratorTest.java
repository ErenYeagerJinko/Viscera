package com.viscera.engine.generation;

import com.viscera.engine.model.Enemy;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Host;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.TileType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FloorGeneratorTest {

    @Test
    @DisplayName("Should generate valid reachable floor with 4 sections and exit door")
    void testFloorGeneration() {
        FloorGenerator gen = new FloorGenerator(123456L);
        Floor floor = gen.generateFloor(1);

        assertNotNull(floor);
        assertEquals(1, floor.getFloorNumber());
        assertTrue(floor.getWidth() >= 36);
        assertTrue(floor.getHeight() >= 24);
        assertEquals(4, floor.getSections().size());

        Position start = floor.getStartPosition();
        Position exit = floor.getExitPosition();

        assertNotNull(start);
        assertNotNull(exit);
        assertNotEquals(start, exit);

        // Verify exit tile type
        assertEquals(TileType.EXIT_DOOR, floor.getTile(exit).getActualType());

        // Verify BFS reachability
        int pathLen = gen.calculateShortestPath(floor, start, exit);
        assertTrue(pathLen > 0, "Start and exit must be connected by a walkable path");
        assertTrue(floor.getParTurns() > 0);
    }

    @Test
    @DisplayName("Should produce bit-identical floors given the same seed")
    void testGenerationDeterminism() {
        long seed = 987654321L;
        FloorGenerator gen1 = new FloorGenerator(seed);
        FloorGenerator gen2 = new FloorGenerator(seed);

        Floor floor1 = gen1.generateFloor(2);
        Floor floor2 = gen2.generateFloor(2);

        assertEquals(floor1.getWidth(), floor2.getWidth());
        assertEquals(floor1.getHeight(), floor2.getHeight());
        assertEquals(floor1.getStartPosition(), floor2.getStartPosition());
        assertEquals(floor1.getExitPosition(), floor2.getExitPosition());
        assertEquals(floor1.getParTurns(), floor2.getParTurns());

        for (int y = 0; y < floor1.getHeight(); y++) {
            for (int x = 0; x < floor1.getWidth(); x++) {
                assertEquals(
                        floor1.getTile(x, y).getActualType(),
                        floor2.getTile(x, y).getActualType()
                );
            }
        }
    }

    @Test
    @DisplayName("Should place unpossessed hosts and spend threat budget on enemies across sections (Seeds: 0x5EED, 42, 777)")
    void testHostAndEnemyPlacementWithThreatBudget() {
        long[] testSeeds = {0x5EEDL, 42L, 777L};

        for (long seed : testSeeds) {
            FloorGenerator gen = new FloorGenerator(seed);
            Floor floor = gen.generateFloor(1);

            List<Host> hosts = gen.getGeneratedHosts();
            assertNotNull(hosts, "Generated hosts list must not be null for seed " + seed);
            assertFalse(hosts.isEmpty(), "Generated hosts must not be empty for seed " + seed);
            assertTrue(hosts.size() >= 4 && hosts.size() <= 8,
                    "Expected 1-2 unpossessed hosts per section (4-8 total) on seed " + seed + ", got: " + hosts.size());

            List<Enemy> enemies = gen.getGeneratedEnemies();
            assertNotNull(enemies, "Generated enemies list must not be null for seed " + seed);
            assertFalse(enemies.isEmpty(), "Generated enemies must not be empty for seed " + seed);

            BudgetManager bm = gen.getBudgetManager();
            assertNotNull(bm);
            assertTrue(bm.getRemainingThreatBudget() < 25,
                    "Threat budget should be spent until no enemy can be afforded for seed " + seed +
                            " (remaining: " + bm.getRemainingThreatBudget() + ")");

            GameBoard board = new GameBoard(floor);
            gen.populateEntities(board);
            assertEquals(hosts.size() + enemies.size() + gen.getGeneratedHazards().size(), board.getEntities().size());
        }
    }

    @Test
    @DisplayName("Should generate ample hosts and enemies across all floors 1 to 6 on seeded runs")
    void testProgressionAcrossAllFloorsHasHostsAndEnemies() {
        long[] testSeeds = {0x5EEDL, 42L, 777L};

        for (long seed : testSeeds) {
            FloorGenerator gen = new FloorGenerator(seed);

            for (int floorNum = 1; floorNum <= 6; floorNum++) {
                Floor floor = gen.generateFloor(floorNum);
                assertNotNull(floor, "Floor " + floorNum + " must generate for seed " + seed);

                List<Host> hosts = gen.getGeneratedHosts();
                assertFalse(hosts.isEmpty(), "Floor " + floorNum + " must have hosts on seed " + seed);
                assertTrue(hosts.size() >= 4, "Floor " + floorNum + " should have at least 4 hosts on seed " + seed);

                List<Enemy> enemies = gen.getGeneratedEnemies();
                assertFalse(enemies.isEmpty(), "Floor " + floorNum + " must have enemies on seed " + seed);
                assertTrue(enemies.size() >= 3, "Floor " + floorNum + " should have at least 3 enemies on seed " + seed);

                BudgetManager bm = gen.getBudgetManager();
                assertNotNull(bm);
                assertTrue(bm.getRemainingThreatBudget() < 25,
                        "Threat budget should be spent on floor " + floorNum + " for seed " + seed +
                                " (remaining: " + bm.getRemainingThreatBudget() + ")");
            }
        }
    }

    @Test
    @DisplayName("Should guarantee at least 1 unpossessed host in intermediate sections 1 and 2 is on or within 1-2 tiles of BFS path")
    void testPathAdjacentHostPlacementInIntermediateSections() {
        long[] testSeeds = {0x5EEDL, 42L, 777L, 12345L};

        for (long seed : testSeeds) {
            FloorGenerator gen = new FloorGenerator(seed);
            Floor floor = gen.generateFloor(1);
            List<Position> bfsPath = gen.findShortestPath(floor, floor.getStartPosition(), floor.getExitPosition());
            assertFalse(bfsPath.isEmpty());

            List<Host> hosts = gen.getGeneratedHosts();

            // At least one intermediate host along the primary BFS path must be within 2 tiles of the path
            boolean foundPathAdjacentInIntermediate = false;
            for (Host host : hosts) {
                if (host.getHomeSectionIndex() == 1 || host.getHomeSectionIndex() == 2) {
                    int distToPath = bfsPath.stream()
                            .mapToInt(p -> p.manhattanDistance(host.getPosition()))
                            .min()
                            .orElse(999);
                    if (distToPath <= 2) {
                        foundPathAdjacentInIntermediate = true;
                        break;
                    }
                }
            }
            assertTrue(foundPathAdjacentInIntermediate,
                    "Intermediate sections must contain at least 1 host within 2 tiles of primary BFS path on seed " + seed);

            // Furthermore, any intermediate section that intersects the BFS path must have a host adjacent to it
            for (int secIdx = 1; secIdx <= 2; secIdx++) {
                com.viscera.engine.model.Section sec = floor.getSections().get(secIdx);
                boolean pathCrossesSection = bfsPath.stream().anyMatch(sec::contains);
                if (pathCrossesSection) {
                    List<Host> sectionHosts = hosts.stream()
                            .filter(h -> sec.contains(h.getPosition()))
                            .toList();
                    assertFalse(sectionHosts.isEmpty(), "Traversed section " + secIdx + " must have hosts on seed " + seed);

                    boolean foundInCrossed = sectionHosts.stream()
                            .anyMatch(h -> bfsPath.stream().mapToInt(p -> p.manhattanDistance(h.getPosition())).min().orElse(999) <= 2);
                    assertTrue(foundInCrossed,
                            "Traversed section " + secIdx + " must contain a host within 2 tiles of BFS path on seed " + seed);
                }
            }
        }
    }
}
