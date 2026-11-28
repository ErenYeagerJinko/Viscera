package com.viscera.client.ui.render;

import javafx.geometry.Rectangle2D;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GameArtTest {
    @Test
    void stoneFloorKeepsItsEntireFrame() {
        assertEquals(new Rectangle2D(0, 0, 93, 90), GameArt.FLOOR.sourceBounds(93, 90));
    }

    @Test
    void parasiteUsesFullFrameBoundsBeforeAutoTrim() {
        assertEquals(new Rectangle2D(0, 0, 128, 128), GameArt.PARASITE.sourceBounds(128, 128));
    }

    @Test
    void allNewArtAssetsArePresentOnClasspath() {
        for (GameArt art : GameArt.values()) {
            assertNotNull(getClass().getResource(art.resourcePath()), "Missing art for " + art);
        }
    }
}
