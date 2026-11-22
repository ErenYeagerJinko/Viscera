package com.viscera.engine.pattern.builder;

import com.viscera.engine.model.CrawlerEnemy;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.GuardHost;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.Section;
import com.viscera.engine.model.SpikeHazard;
import com.viscera.engine.model.TileType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FloorBuilderTest {

    @Test
    @DisplayName("Should build a valid floor with complete step-by-step assembly")
    void testCompleteFloorAssembly() {
        Position start = new Position(1, 1);
        Position exit = new Position(8, 8);

        FloorBuilder builder = new FloorBuilder(1, 10, 10)
                .setTile(start, TileType.FLOOR)
                .setTile(exit, TileType.EXIT_DOOR)
                .setStartPosition(start)
                .setExitPosition(exit)
                .setParTurns(25)
                .addSection(new Section(0, 0, 0, 5, 5, 3.0f))
                .placeHost(new GuardHost(new Position(2, 2)))
                .placeEnemy(new CrawlerEnemy(new Position(3, 3)))
                .placeHazard(new SpikeHazard(new Position(4, 4)));

        Floor floor = builder.build();

        assertNotNull(floor);
        assertEquals(1, floor.getFloorNumber());
        assertEquals(10, floor.getWidth());
        assertEquals(10, floor.getHeight());
        assertEquals(start, floor.getStartPosition());
        assertEquals(exit, floor.getExitPosition());
        assertEquals(25, floor.getParTurns());
        assertEquals(1, floor.getSections().size());

        assertEquals(1, builder.getPlacedHosts().size());
        assertEquals(1, builder.getPlacedEnemies().size());
        assertEquals(1, builder.getPlacedHazards().size());

        GameBoard board = builder.buildBoard();
        assertNotNull(board);
        assertTrue(board.isOccupied(new Position(2, 2)));
        assertTrue(board.isOccupied(new Position(3, 3)));
    }

    @Test
    @DisplayName("Should assemble floor with multiple sections and entities via collections")
    void testBulkCollectionAssembly() {
        FloorBuilder builder = new FloorBuilder(2, 12, 12)
                .addSection(new Section(0, 0, 0, 6, 12, 2.5f))
                .addSection(new Section(1, 6, 0, 6, 12, 2.5f))
                .placeHosts(List.of(new GuardHost(new Position(1, 1))))
                .placeEnemies(List.of(new CrawlerEnemy(new Position(7, 7))))
                .placeHazards(List.of(new SpikeHazard(new Position(2, 2))));

        Floor floor = builder.build();
        assertEquals(2, floor.getSections().size());
        assertEquals(1, builder.getPlacedHosts().size());
        assertEquals(1, builder.getPlacedEnemies().size());
        assertEquals(1, builder.getPlacedHazards().size());
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException when dimensions are non-positive")
    void testInvalidDimensions() {
        assertThrows(IllegalArgumentException.class, () -> new FloorBuilder(1, 0, 10));
        assertThrows(IllegalArgumentException.class, () -> new FloorBuilder(1, 10, -5));
    }
}
