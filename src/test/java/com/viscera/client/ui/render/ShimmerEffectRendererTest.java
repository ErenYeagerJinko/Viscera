package com.viscera.client.ui.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Most of a fresh floor is believed, so the shimmer has to stay faint and calm. */
class ShimmerEffectRendererTest {

    @Test
    void staysFaintAndNeverFlashesBright() {
        for (double t = 0; t < 4; t += 0.01) {
            double a = ShimmerEffectRenderer.alpha(t, 7, false);
            assertTrue(a >= 0.15 && a <= 0.45, "alpha " + a + " at " + t);
        }
    }

    @Test
    void neighbouringTilesPulseTogetherInsteadOfRippling() {
        double here = ShimmerEffectRenderer.alpha(0.3, 10, false);
        double next = ShimmerEffectRenderer.alpha(0.3, 11, false);

        assertTrue(Math.abs(here - next) < 0.03, "neighbours differ by " + Math.abs(here - next));
    }

    @Test
    void pulseIsSlowerThanAFlicker() {
        assertTrue(ShimmerEffectRenderer.CYCLE_SECONDS >= 1.0);
    }

    @Test
    void reducedMotionIsStatic() {
        assertEquals(ShimmerEffectRenderer.alpha(0.0, 3, true), ShimmerEffectRenderer.alpha(1.7, 9, true));
    }
}
