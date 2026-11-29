package com.viscera.engine.pattern.strategy;

import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.ScoutHost;
import com.viscera.engine.model.Tile;
import com.viscera.engine.model.TileType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FlareAbilityTest {

    @Test
    @DisplayName("Should reveal and verify 3x3 area around remote target coordinate")
    void testExecuteFlare() {
        Floor floor = new Floor(1, 15, 15);
        for (int y = 0; y < 15; y++) {
            for (int x = 0; x < 15; x++) {
                floor.setTile(x, y, new Tile(new Position(x, y), TileType.FLOOR));
            }
        }
        GameBoard board = new GameBoard(floor);
        ScoutHost scout = new ScoutHost(new Position(1, 1));

        Position remoteTarget = new Position(10, 10);
        FlareAbility flare = new FlareAbility(remoteTarget);

        assertEquals("Flare", flare.getAbilityName());
        assertEquals(7, flare.getCooldownTurns());

        Tile centerTile = floor.getTile(remoteTarget);
        assertFalse(centerTile.isVerified());

        flare.execute(board, null, scout);

        assertTrue(centerTile.isVerified());
        assertFalse(scout.isAbilityReady()); // Cooldown triggered
    }

    @Test
    @DisplayName("Should reveal large area (radius 8) bounded by floor")
    void testRevealedArea() {
        Floor floor = new Floor(1, 10, 10);
        FlareAbility flare = new FlareAbility();
        List<Position> area = flare.getRevealedArea(new Position(5, 5), floor);

        assertEquals(100, area.size());
        assertTrue(area.contains(new Position(4, 4)));
        assertTrue(area.contains(new Position(5, 5)));
        assertTrue(area.contains(new Position(6, 6)));
        assertTrue(area.contains(new Position(0, 0)));
    }
}
