package com.viscera.client.ui.screen;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class MapViewTest {

    private final MapView top = MapView.of(false, 36, 24);
    private final MapView iso = MapView.of(true, 36, 24);

    @Test
    void topDownCentresAndClicks() {
        assertEquals(16 * 32 + 16, top.centerX(16, 11));
        assertEquals(11 * 32 + 16, top.centerY(16, 11));
        assertArrayEquals(new int[]{16, 11}, top.tileAt(16 * 32 + 5, 11 * 32 + 30));
        assertEquals(36 * 32, top.pixelWidth());
    }

    @Test
    void isometricClickOnATileCentreGivesThatTile() {
        for (int y = 0; y < 24; y += 3) {
            for (int x = 0; x < 36; x += 5) {
                assertArrayEquals(new int[]{x, y}, iso.tileAt(iso.centerX(x, y), iso.centerY(x, y)),
                        "tile " + x + "," + y);
            }
        }
    }

    @Test
    void isometricClickNearTheEdgeOfADiamondStaysInside() {
        double cx = iso.centerX(10, 8);
        double cy = iso.centerY(10, 8);

        assertArrayEquals(new int[]{10, 8}, iso.tileAt(cx + 25, cy));
        assertArrayEquals(new int[]{10, 8}, iso.tileAt(cx - 25, cy));
        assertArrayEquals(new int[]{10, 8}, iso.tileAt(cx, cy + 12));
        assertArrayEquals(new int[]{10, 8}, iso.tileAt(cx, cy - 12));
    }

    @Test
    void isometricNeighboursAreHalfATileApart() {
        assertEquals(32, iso.centerX(11, 8) - iso.centerX(10, 8));
        assertEquals(16, iso.centerY(11, 8) - iso.centerY(10, 8));
        assertEquals((36 + 24) * 32, iso.pixelWidth());
    }
}
