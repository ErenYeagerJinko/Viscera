package com.viscera.api.controller;

import com.viscera.api.dto.FloorDto;
import com.viscera.api.dto.RunResponse;
import com.viscera.api.dto.TileDto;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VisibilityFilterTest {

    private static RunResponse view(float previewTimeLeft, TileDto... tiles) {
        return new RunResponse("r1", 1, 0, previewTimeLeft, 100, 3, new FloorDto(5, 1, List.of(tiles)),
                List.of(), List.of(), false, false);
    }

    private static TileDto at(RunResponse r, int x) {
        return r.getFloor().getTiles().stream().filter(t -> t.getX() == x).findFirst().orElseThrow();
    }

    @Test
    void unverifiedTilesAllShimmerSoLiesAreNotRevealed() {
        // the service marks only the lie as shimmering; that would tell the player which tile lies
        RunResponse raw = view(0, new TileDto(0, 0, "FLOOR", true, false), new TileDto(1, 0, "FLOOR", false, false));

        RunResponse safe = VisibilityFilter.apply(raw);

        assertTrue(at(safe, 0).isShimmering());
        assertTrue(at(safe, 1).isShimmering(), "an honest believed tile looks the same as a lie");
    }

    @Test
    void unverifiedHazardsAreSentAsFloor() {
        RunResponse raw = view(0, new TileDto(0, 0, "SPIKES", false, false),
                new TileDto(1, 0, "POISON_VENT", false, false), new TileDto(2, 0, "DEEP_WATER", false, false),
                new TileDto(3, 0, "SPIKE", false, false));

        RunResponse safe = VisibilityFilter.apply(raw);

        for (int x = 0; x < 4; x++) {
            assertEquals("FLOOR", at(safe, x).getVisualType(), "tile " + x);
            assertTrue(at(safe, x).isShimmering());
        }
    }

    @Test
    void verifiedTilesKeepTheirTypeAndDontShimmer() {
        RunResponse raw = view(0, new TileDto(0, 0, "SPIKES", true, true), new TileDto(1, 0, "WALL", false, true));

        RunResponse safe = VisibilityFilter.apply(raw);

        assertEquals("SPIKES", at(safe, 0).getVisualType());
        assertFalse(at(safe, 0).isShimmering());
        assertEquals("WALL", at(safe, 1).getVisualType());
    }

    @Test
    void previewIsSentUnchanged() {
        RunResponse raw = view(3.0f, new TileDto(0, 0, "SPIKES", false, false));

        assertSame(raw, VisibilityFilter.apply(raw));
    }

    @Test
    void originalResponseIsNotChanged() {
        TileDto hazard = new TileDto(0, 0, "SPIKES", false, false);
        RunResponse raw = view(0, hazard);

        VisibilityFilter.apply(raw);

        assertEquals("SPIKES", hazard.getVisualType());
        assertEquals(3, VisibilityFilter.apply(raw).getTurnCount(), "other fields are copied");
    }

    @Test
    void hudFieldsAreKept() {
        RunResponse raw = view(0, new TileDto(0, 0, "FLOOR", false, false));
        raw.setParTurns(17);
        raw.setRecallsRemaining(1);
        raw.setLiesCaught(2);
        raw.setSeed(0x5EEDL);

        RunResponse safe = VisibilityFilter.apply(raw);

        assertEquals(0x5EEDL, safe.getSeed());
        assertEquals(17, safe.getParTurns());
        assertEquals(1, safe.getRecallsRemaining());
        assertEquals(2, safe.getLiesCaught());
    }

    @Test
    void nullsAreHandled() {
        assertEquals(null, VisibilityFilter.apply(null));
        RunResponse noFloor = new RunResponse();
        assertSame(noFloor, VisibilityFilter.apply(noFloor));
    }
}
