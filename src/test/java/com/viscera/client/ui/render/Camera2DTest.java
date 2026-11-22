package com.viscera.client.ui.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class Camera2DTest {
    private final Camera2D camera = new Camera2D(640, 256, 480, 192);

    @Test
    void repeatedInputAccumulatesBeforeTheFirstFrame() {
        camera.panBy(32, 32);
        camera.panBy(32, 0);
        camera.update(false);
        assertEquals(9.6, camera.x(), 0.001);
        assertEquals(4.8, camera.y(), 0.001);
        camera.update(true);
        assertEquals(64, camera.x());
        assertEquals(32, camera.y());
    }

    @Test
    void clampsAtAllFourEdgesAndConvergesExactly() {
        camera.panBy(900, 900);
        for (int i = 0; i < 100; i++) {
            camera.update(false);
        }
        assertEquals(160, camera.x());
        assertEquals(64, camera.y());
        camera.panBy(-900, -900);
        camera.update(true);
        assertEquals(0, camera.x());
        assertEquals(0, camera.y());
    }

    @Test
    void centerOnPutsThePointInTheMiddleAndClampsAtEdges() {
        camera.centerOn(320, 128);
        camera.update(true);
        assertEquals(80, camera.x());
        assertEquals(32, camera.y());

        camera.centerOn(0, 0);
        camera.update(true);
        assertEquals(0, camera.x());
        assertEquals(0, camera.y());

        camera.centerOn(10_000, 10_000);
        camera.update(true);
        assertEquals(160, camera.x());
        assertEquals(64, camera.y());
    }

    @Test
    void resizingClampsCurrentAndPendingPositionsIndependentlyPerAxis() {
        camera.panBy(900, 900);
        camera.update(true);
        camera.resize(800, 240);
        assertEquals(0, camera.x());
        assertEquals(16, camera.y());
        camera.resize(400, 100);
        camera.update(true);
        assertEquals(0, camera.x());
        assertEquals(16, camera.y());
    }
}
