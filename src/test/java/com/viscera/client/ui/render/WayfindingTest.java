package com.viscera.client.ui.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pointers toward off-screen things, the preview zoom and the minimap distances. */
class WayfindingTest {

    @Test
    void aTargetOnScreenNeedsNoPointer() {
        assertNull(Wayfinding.edgePoint(800, 600, 400, 300, 30));
        assertNull(Wayfinding.edgePoint(800, 600, 40, 40, 30));
    }

    @Test
    void aPointerSitsOnTheEdgeFacingTheTarget() {
        double[] right = Wayfinding.edgePoint(800, 600, 2000, 300, 30);
        assertNotNull(right);
        assertEquals(770, right[0], 1e-9, "on the right edge, inset");
        assertEquals(300, right[1], 1e-9, "level with the target");
        assertEquals(0, right[2], 1e-9, "facing right");

        double[] below = Wayfinding.edgePoint(800, 600, 400, 5000, 30);
        assertEquals(570, below[1], 1e-9);
        assertEquals(Math.PI / 2, below[2], 1e-9, "facing down");
    }

    @Test
    void aDiagonalTargetMeetsWhicheverEdgeComesFirst() {
        double[] p = Wayfinding.edgePoint(800, 600, 1400, 1300, 30);
        assertTrue(p[1] == 570 || p[0] == 770, "on the bottom or the right edge");
        assertTrue(p[0] >= 30 && p[0] <= 770 && p[1] >= 30 && p[1] <= 570, "inside the inset frame");
        assertEquals(Math.atan2(1000, 1000), p[2], 1e-9);
    }

    @Test
    void theArrowTipLeadsInTheDirectionOfTheTarget() {
        for (double a = -Math.PI; a < Math.PI; a += Math.PI / 8) {
            double[][] arrow = Wayfinding.arrowhead(0, 0, a);
            double tip = Math.atan2(arrow[1][0], arrow[0][0]);
            assertEquals(0, Math.sin(tip - a), 1e-9, "the tip faces " + Math.toDegrees(a));
            assertTrue(Math.cos(tip - a) > 0);
            for (int i = 1; i < 3; i++) {
                assertTrue(Math.hypot(arrow[0][i], arrow[1][i]) < Math.hypot(arrow[0][0], arrow[1][0]),
                        "the back corners stay closer than the tip");
            }
        }
    }

    @Test
    void thePreviewZoomFitsTheBoxButStaysReadable() {
        assertEquals(2, Wayfinding.fitZoom(960, 540, 300, 200, 2), "never closer than normal");
        assertEquals(0.5, Wayfinding.fitZoom(960, 540, 1920, 800, 2), 1e-9, "fits the width");
        assertEquals(0.45, Wayfinding.fitZoom(960, 540, 9000, 9000, 2), 1e-9, "but not unreadably small");
        assertEquals(2, Wayfinding.fitZoom(0, 540, 300, 200, 2), "no view yet: normal zoom");
    }

    @Test
    void distancesAreWholeTiles() {
        assertEquals(5, Wayfinding.tiles(0, 0, 3, 4));
        assertEquals(0, Wayfinding.tiles(2, 2, 2, 2));
    }
}
