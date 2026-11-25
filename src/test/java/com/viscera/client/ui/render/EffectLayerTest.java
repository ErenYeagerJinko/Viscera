package com.viscera.client.ui.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Bursts and floating numbers over the map. */
class EffectLayerTest {

    @Test
    void aBurstPlaysEachFrameOnceThenEnds() {
        double frame = 1 / EffectLayer.BURST_FPS;
        assertEquals(0, EffectLayer.burstIndex(8, 0));
        assertEquals(5, EffectLayer.burstIndex(8, 5.5 * frame));
        assertEquals(-1, EffectLayer.burstIndex(8, 8 * frame), "over");
        assertEquals(-1, EffectLayer.burstIndex(8, -0.1), "not started");
        assertEquals(-1, EffectLayer.burstIndex(0, 0.1), "no frames");
    }

    @Test
    void aNumberRisesQuicklyThenSlowsAndFadesAtTheEnd() {
        double half = EffectLayer.popupRise(EffectLayer.POPUP_SECONDS / 2, false);
        assertTrue(half > 0.5, "eases out: more than half the way at half the time");
        assertEquals(1, EffectLayer.popupRise(EffectLayer.POPUP_SECONDS * 2, false));
        assertEquals(0, EffectLayer.popupRise(0.3, true), "reduced motion: it stays put");

        assertEquals(1, EffectLayer.popupAlpha(0.1));
        assertTrue(EffectLayer.popupAlpha(EffectLayer.POPUP_SECONDS * 0.9) < 0.5);
        assertEquals(0, EffectLayer.popupAlpha(EffectLayer.POPUP_SECONDS));
    }

    @Test
    void numbersCarryTheirSign() {
        assertEquals("-6", new EffectLayer.Popup(-6, false, 1, 1, 0).text());
        assertEquals("+4", new EffectLayer.Popup(4, true, 1, 1, 0).text());
    }

    @Test
    void onlyThePacksEffectsAreAccepted() {
        new EffectLayer.Burst("possession", 1, 1, 0);
        assertThrows(IllegalArgumentException.class, () -> new EffectLayer.Burst("confetti", 1, 1, 0));
        assertThrows(IllegalArgumentException.class, () -> new EffectLayer.Popup(-1, false, 1, 1, Double.NaN));
    }

    @Test
    void effectsAreDroppedOnceSurelyOver() {
        assertFalse(EffectLayer.over(10, 11));
        assertTrue(EffectLayer.over(10, 12.5));
    }

    @Test
    void theNamedFramesExistInThePack() {
        // the effects pack is shared outside git; this check runs where it is installed
        org.junit.jupiter.api.Assumptions.assumeTrue(getClass().getResource("/effects/damage/damage_00.png") != null);
        for (String name : new String[]{"damage", "bomber_explosion", "lie_caught", "brace", "echo_pulse", "flare", "mend"}) {
            assertTrue(getClass().getResource("/effects/" + name + "/" + name + "_00.png") != null, name);
        }
        assertTrue(getClass().getResource("/effects/effects_possession-burst.png") != null);
    }
}
