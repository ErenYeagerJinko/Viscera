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
    void tinyParasiteUsesTheOccupiedPartOfItsIdleFrame() {
        assertEquals(new Rectangle2D(31, 87, 62, 37), GameArt.PARASITE.sourceBounds(128, 128));
    }

    @Test
    void cautionSamplesOnlyTheQuestionMarkFromTheAccessibilitySheet() {
        Rectangle2D icon = GameArt.CAUTION.sourceBounds(2048, 1024);
        assertTrue(icon.getMinX() >= 512 && icon.getMaxX() <= 1024);
        assertTrue(icon.getMinY() >= 0 && icon.getMaxY() <= 512);
        assertEquals(icon.getWidth(), icon.getHeight());
    }

    @Test
    void incompatibleSheetReportsTheResourceWhichNeedsReplacing() {
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> GameArt.CAUTION.sourceBounds(512, 512));
        assertTrue(error.getMessage().contains("colourblind-safe-icon-variants.png"));
    }
}
