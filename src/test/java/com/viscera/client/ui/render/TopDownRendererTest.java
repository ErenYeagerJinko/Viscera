package com.viscera.client.ui.render;

import com.viscera.client.ui.render.TopDownRenderer.Cell;
import com.viscera.client.ui.render.TopDownRenderer.Terrain;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TopDownRendererTest {
    @Test
    void unverifiedHazardsAllBecomeTheSameCautionMarker() {
        for (Terrain hazard : new Terrain[]{Terrain.SPIKES, Terrain.POISON_VENT, Terrain.DEEP_WATER}) {
            assertEquals(Terrain.CAUTION, new Cell(1, 2, hazard, true).terrain());
            assertEquals(hazard, new Cell(1, 2, hazard, false).terrain());
        }
    }

    @Test
    void ordinaryBelievedTerrainKeepsTheHostsReportedAppearance() {
        for (Terrain terrain : new Terrain[]{Terrain.FLOOR, Terrain.WALL, Terrain.EXIT}) {
            assertEquals(terrain, new Cell(1, 2, terrain, true).terrain());
        }
    }
}
