package com.viscera.client.ui.component;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A run of lies updates the banner without shaking the screen on every step. */
class BeliefOverlayTest {

    @Test
    void aLieWhileTheLastBannerIsUpIsARepeat() {
        assertTrue(BeliefOverlay.isRepeat(0));
        assertTrue(BeliefOverlay.isRepeat(0.4));
        assertTrue(BeliefOverlay.isRepeat(BeliefOverlay.LIE_BANNER.toSeconds() - 0.01));
    }

    @Test
    void aLieAfterTheBannerHasGoneShakesAgain() {
        assertFalse(BeliefOverlay.isRepeat(BeliefOverlay.LIE_BANNER.toSeconds()));
        assertFalse(BeliefOverlay.isRepeat(5));
        assertFalse(BeliefOverlay.isRepeat(Double.POSITIVE_INFINITY), "the first lie of a run");
        assertFalse(BeliefOverlay.isRepeat(-1), "a clock that went backwards is not a repeat");
    }
}
