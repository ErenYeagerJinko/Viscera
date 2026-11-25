package com.viscera.client.ui.screen;

import com.viscera.client.ui.render.GameArt;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The camera shake and which pack burst goes with each animation. */
class ShakeAndBurstTest {

    @Test
    void aShakeDiesAwayAndIsStillOutsideItsTime() {
        assertArrayEquals(new double[]{0, 0}, GamePlayScreen.shakeOffset(-0.1, 0.2, 6), 1e-9);
        assertArrayEquals(new double[]{0, 0}, GamePlayScreen.shakeOffset(0.2, 0.2, 6), 1e-9);
        assertArrayEquals(new double[]{0, 0}, GamePlayScreen.shakeOffset(0.05, 0.2, 0), 1e-9);
        for (double t = 0; t < 0.2; t += 0.01) {
            double[] o = GamePlayScreen.shakeOffset(t, 0.2, 6);
            assertTrue(Math.hypot(o[0], o[1]) <= 6 * Math.sqrt(2) * Math.pow(1 - t / 0.2, 2) + 1e-9, "never grows");
        }
    }

    @Test
    void eachAnimationGetsItsBurst() {
        assertEquals("damage", GamePlayScreen.burstFor(new RunView.Effect(GameArt.CRAWLER, "death", 1, 1)));
        assertEquals("bomber_explosion", GamePlayScreen.burstFor(new RunView.Effect(GameArt.BOMBER, "death", 1, 1)));
        assertEquals("possession", GamePlayScreen.burstFor(new RunView.Effect(GameArt.PARASITE, "possess", 1, 1)));
        assertEquals("brace", GamePlayScreen.burstFor(new RunView.Effect(GameArt.GUARD, "ability", 1, 1)));
        assertEquals("echo_pulse", GamePlayScreen.burstFor(new RunView.Effect(GameArt.BAT, "ability", 1, 1)));
        assertEquals("flare", GamePlayScreen.burstFor(new RunView.Effect(GameArt.SCOUT, "ability", 1, 1)));
        assertEquals("mend", GamePlayScreen.burstFor(new RunView.Effect(GameArt.MEDIC, "ability", 1, 1)));
        assertNull(GamePlayScreen.burstFor(new RunView.Effect(GameArt.PARASITE, "eject", 1, 1)));
        assertNull(GamePlayScreen.burstFor(new RunView.Effect(GameArt.SCOUT, "death", 1, 1)), "a host's fall shows plainly");
    }
}
