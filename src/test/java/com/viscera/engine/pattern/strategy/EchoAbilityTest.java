package com.viscera.engine.pattern.strategy;

import com.viscera.engine.model.BatHost;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.Tile;
import com.viscera.engine.model.TileType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EchoAbilityTest {

    @Test
    @DisplayName("Should reveal and verify all tiles within radius 5 on execution")
    void testExecuteEcho() {
        Floor floor = new Floor(1, 20, 20);
        for (int y = 0; y < 20; y++) {
            for (int x = 0; x < 20; x++) {
                floor.setTile(x, y, new Tile(new Position(x, y), TileType.FLOOR));
            }
        }
        GameBoard board = new GameBoard(floor);
        BatHost bat = new BatHost(new Position(10, 10));

        EchoAbility echo = new EchoAbility();
        assertEquals("Echo", echo.getAbilityName());
        assertEquals(5, echo.getCooldownTurns());

        // Target tile before echo
        Tile tileNear = floor.getTile(10, 14); // Distance = 4 (< 5)
        Tile tileFar = floor.getTile(10, 18);  // Distance = 8 (> 5)
        assertFalse(tileNear.isVerified());
        assertFalse(tileFar.isVerified());

        echo.execute(board, null, bat);

        assertTrue(tileNear.isVerified());
        assertFalse(tileFar.isVerified());
        assertFalse(bat.isAbilityReady()); // Cooldown triggered
    }

    @Test
    @DisplayName("Should calculate Euclidean circular area of tiles")
    void testRevealedAreaBounds() {
        Floor floor = new Floor(1, 15, 15);
        EchoAbility echo = new EchoAbility();
        List<Position> area = echo.getRevealedArea(new Position(7, 7), floor);

        assertFalse(area.isEmpty());
        assertTrue(area.contains(new Position(7, 7)));
        assertTrue(area.contains(new Position(7, 2))); // Exactly 5 tiles north
        assertFalse(area.contains(new Position(7, 1))); // 6 tiles north
    }
}
