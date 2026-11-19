package com.viscera.engine.generation;

import com.viscera.engine.model.Floor;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.TileType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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
}
