package com.viscera.client.ui.render;

import com.viscera.client.ui.render.TopDownRenderer.Cell;
import com.viscera.client.ui.render.TopDownRenderer.Terrain;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class BeliefChangesTest {

    private static Cell seen(int x, int y, Terrain t) {
        return new Cell(x, y, t, false);
    }

    private static Cell memory(int x, int y, Terrain t) {
        return new Cell(x, y, t, true);
    }

    @Test
    void onlyBelievedTilesTouchingVerifiedGroundShimmer() {
        // row: seen, memory, memory, memory
        List<Cell> cells = List.of(seen(0, 0, Terrain.FLOOR), memory(1, 0, Terrain.FLOOR),
                memory(2, 0, Terrain.FLOOR), memory(3, 0, Terrain.WALL));

        int[] edge = BeliefChanges.frontier(BeliefChanges.grid(4, 1, cells));

        assertArrayEquals(new int[]{1, 0, BeliefChanges.LEFT}, edge, "only the memory next to what was seen");
    }

    @Test
    void frontierRecordsEverySideThatTouchesVerifiedGround() {
        // a believed tile in the middle of a plus of verified tiles
        List<Cell> cells = List.of(memory(1, 1, Terrain.FLOOR), seen(0, 1, Terrain.FLOOR), seen(2, 1, Terrain.FLOOR),
                seen(1, 0, Terrain.FLOOR), seen(1, 2, Terrain.FLOOR));

        int[] edge = BeliefChanges.frontier(BeliefChanges.grid(3, 3, cells));

        assertEquals(BeliefChanges.LEFT | BeliefChanges.RIGHT | BeliefChanges.UP | BeliefChanges.DOWN, edge[2]);
    }

    @Test
    void aFloorFullOfMemoryHasNoFrontier() {
        List<Cell> cells = List.of(memory(0, 0, Terrain.FLOOR), memory(1, 0, Terrain.WALL));

        assertEquals(0, BeliefChanges.frontier(BeliefChanges.grid(2, 1, cells)).length);
    }

    @Test
    void verifiedTilesDevelopAndOthersDoNotMove() {
        Cell[][] before = BeliefChanges.grid(3, 1, List.of(memory(0, 0, Terrain.FLOOR), memory(1, 0, Terrain.FLOOR),
                seen(2, 0, Terrain.WALL)));
        List<Cell> after = List.of(seen(0, 0, Terrain.FLOOR), memory(1, 0, Terrain.FLOOR), seen(2, 0, Terrain.WALL));

        int[] changed = BeliefChanges.changed(before, after);

        assertArrayEquals(new int[]{0, 0, 1}, changed, "just the tile that went from memory to sight");
    }

    @Test
    void previewTilesFadeBackIntoMemory() {
        Cell[][] preview = BeliefChanges.grid(2, 1, List.of(seen(0, 0, Terrain.FLOOR), seen(1, 0, Terrain.WALL)));
        List<Cell> after = List.of(memory(0, 0, Terrain.FLOOR), memory(1, 0, Terrain.WALL));

        int[] changed = BeliefChanges.changed(preview, after);

        assertArrayEquals(new int[]{0, 0, 0, 1, 0, 0}, changed, "both fade, neither counts as developing");
    }

    @Test
    void newlySeenTilesFadeIn() {
        Cell[][] before = BeliefChanges.grid(2, 1, List.of(seen(0, 0, Terrain.FLOOR)));

        int[] changed = BeliefChanges.changed(before, List.of(seen(0, 0, Terrain.FLOOR), memory(1, 0, Terrain.FLOOR)));

        assertArrayEquals(new int[]{1, 0, 0}, changed);
    }

    @Test
    void theLieIsTheMemoryThatTurnedOutDifferent() {
        Cell[][] before = BeliefChanges.grid(3, 1, List.of(memory(0, 0, Terrain.WALL), memory(1, 0, Terrain.FLOOR),
                memory(2, 0, Terrain.FLOOR)));
        // (0,0) was remembered as a wall but is floor; (1,0) was remembered right
        List<Cell> after = List.of(seen(0, 0, Terrain.FLOOR), seen(1, 0, Terrain.FLOOR), memory(2, 0, Terrain.FLOOR));

        assertArrayEquals(new int[]{0, 0}, BeliefChanges.lies(before, after, true));
    }

    @Test
    void noCrackWithoutTheServerSayingALieWasCaught() {
        Cell[][] before = BeliefChanges.grid(1, 1, List.of(memory(0, 0, Terrain.WALL)));

        assertEquals(0, BeliefChanges.lies(before, List.of(seen(0, 0, Terrain.FLOOR)), false).length);
    }

    @Test
    void aBelievedHazardIsTheCautionMarkerUntilSeen() {
        // the client only ever had "?" there, so seeing the real spikes is a change in look, not a lie by itself
        Cell[][] before = BeliefChanges.grid(1, 1, List.of(memory(0, 0, Terrain.SPIKES)));
        List<Cell> after = List.of(seen(0, 0, Terrain.SPIKES));

        assertEquals(Terrain.CAUTION, before[0][0].terrain());
        assertArrayEquals(new int[]{0, 0, 1}, BeliefChanges.changed(before, after));
        assertEquals(0, BeliefChanges.lies(before, after, false).length);
    }
}
