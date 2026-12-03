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

    @Test
    void wallCornerAngleDetectsAllFourDirectionsAndIgnoresStraightWalls() {
        Cell[][] grid = new Cell[3][3];
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                grid[y][x] = new Cell(x, y, Terrain.FLOOR, false);
            }
        }
        // Center wall with N + E walls -> 0 degrees
        grid[1][1] = new Cell(1, 1, Terrain.WALL, false);
        grid[0][1] = new Cell(1, 0, Terrain.WALL, false);
        grid[1][2] = new Cell(2, 1, Terrain.WALL, false);
        assertEquals(0, TopDownRenderer.wallCornerAngle(grid, 1, 1));

        // S + E walls -> 90 degrees
        grid[0][1] = new Cell(1, 0, Terrain.FLOOR, false);
        grid[2][1] = new Cell(1, 2, Terrain.WALL, false);
        assertEquals(90, TopDownRenderer.wallCornerAngle(grid, 1, 1));

        // S + W walls -> 180 degrees
        grid[1][2] = new Cell(2, 1, Terrain.FLOOR, false);
        grid[1][0] = new Cell(0, 1, Terrain.WALL, false);
        assertEquals(180, TopDownRenderer.wallCornerAngle(grid, 1, 1));

        // N + W walls -> 270 degrees
        grid[2][1] = new Cell(1, 2, Terrain.FLOOR, false);
        grid[0][1] = new Cell(1, 0, Terrain.WALL, false);
        assertEquals(270, TopDownRenderer.wallCornerAngle(grid, 1, 1));

        // Straight N + S wall -> -1 (pillar)
        grid[1][0] = new Cell(0, 1, Terrain.FLOOR, false);
        grid[2][1] = new Cell(1, 2, Terrain.WALL, false);
        assertEquals(-1, TopDownRenderer.wallCornerAngle(grid, 1, 1));
    }

    @Test
    void wallSpriteVariantDistributesRoughly58PercentWallsAnd14PercentPerCorner() {
        int[] counts = new int[4];
        int total = 40 * 40;
        for (int y = 0; y < 40; y++) {
            for (int x = 0; x < 40; x++) {
                counts[TopDownRenderer.wallSpriteVariant(x, y)]++;
            }
        }
        double wallRatio = (double) counts[0] / total;
        org.junit.jupiter.api.Assertions.assertTrue(wallRatio >= 0.50 && wallRatio <= 0.66,
                "Expected ~58% walls, got " + wallRatio);
        for (int c = 1; c <= 3; c++) {
            double cornerRatio = (double) counts[c] / total;
            org.junit.jupiter.api.Assertions.assertTrue(cornerRatio >= 0.10 && cornerRatio <= 0.18,
                    "Expected ~14% for corner_0" + c + ", got " + cornerRatio);
        }
    }

    @Test
    void doorFrameIndexStepsFrom1To4Over1Point8Seconds() {
        assertEquals(1, TopDownRenderer.doorFrameIndex(0.0));
        assertEquals(2, TopDownRenderer.doorFrameIndex(0.45));
        assertEquals(3, TopDownRenderer.doorFrameIndex(0.90));
        assertEquals(4, TopDownRenderer.doorFrameIndex(1.35));
        assertEquals(4, TopDownRenderer.doorFrameIndex(1.80));
        assertEquals(4, TopDownRenderer.doorFrameIndex(3.0));
    }
}
