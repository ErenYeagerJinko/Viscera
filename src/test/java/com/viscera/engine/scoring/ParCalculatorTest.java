package com.viscera.engine.scoring;

import com.viscera.engine.model.Floor;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.Tile;
import com.viscera.engine.model.TileType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ParCalculatorTest {

    @Test
    @DisplayName("Should calculate BFS par turns with 1.4x buffer")
    void testBfsParCalculation() {
        Floor floor = new Floor(1, 25, 25);
        for (int y = 0; y < 25; y++) {
            for (int x = 0; x < 25; x++) {
                floor.setTile(x, y, new Tile(new Position(x, y), TileType.FLOOR));
            }
        }
        Position start = new Position(1, 1);
        Position exit = new Position(21, 1); // Manhattan distance = 20
        floor.setStartPosition(start);
        floor.setExitPosition(exit);

        ParCalculator calc = new ParCalculator();
        int par = calc.calculatePar(floor);

        // BFS distance = 20 -> 20 * 1.4 = 28
        assertEquals(28, par);
    }

    @Test
    @DisplayName("Should enforce minimum par turns threshold of 20")
    void testMinimumParTurns() {
        Floor floor = new Floor(1, 10, 10);
        Position start = new Position(1, 1);
        Position exit = new Position(2, 1); // distance = 1
        floor.setStartPosition(start);
        floor.setExitPosition(exit);

        ParCalculator calc = new ParCalculator();
        int par = calc.calculatePar(floor);

        assertEquals(20, par);
    }
}
