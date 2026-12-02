package com.viscera.client.ui.component;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RelicChoiceDialogTest {

    @Test
    void frameUsesChosenWhilePressedOrChosen() {
        assertEquals("/items/relic_frames/frame_chosen.png",
                RelicChoiceDialog.framePath(false, true, false, false));
        assertEquals("/items/relic_frames/frame_chosen.png",
                RelicChoiceDialog.framePath(false, true, true, true));
        assertEquals("/items/relic_frames/frame_chosen.png",
                RelicChoiceDialog.framePath(true, false, false, false));
    }

    @Test
    void frameUsesGoldWhenHoveredOrFocusedAndDefaultOtherwise() {
        assertEquals("/items/relic_frames/frame_gold.png",
                RelicChoiceDialog.framePath(false, false, true, false));
        assertEquals("/items/relic_frames/frame_gold.png",
                RelicChoiceDialog.framePath(false, false, false, true));
        assertEquals("/items/relic_frames/frame_default.png",
                RelicChoiceDialog.framePath(false, false, false, false));
    }
}
