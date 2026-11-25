package com.viscera.client.ui.render;

import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Deaths, abilities, possessions and ejections play once on the rendering clock. */
class OneShotTest {

    private static final double FRAME = 1 / CharacterFrames.ONE_SHOT_FPS;

    @Test
    void aStripPlaysOnceAndHoldsItsLastFrame() {
        assertEquals(0, CharacterFrames.oneShotIndex(8, 0));
        assertEquals(3, CharacterFrames.oneShotIndex(8, 3.5 * FRAME));
        assertEquals(7, CharacterFrames.oneShotIndex(8, 100));
        assertEquals(0, CharacterFrames.oneShotIndex(8, -1), "not started yet");
    }

    @Test
    void aDeathPlaysThenTheBodyFades() {
        double played = 8 * FRAME;
        assertEquals(1, CharacterFrames.oneShotOpacity(true, 8, played / 2, false));
        assertEquals(0.5, CharacterFrames.oneShotOpacity(true, 8, played + CharacterFrames.DEATH_FADE / 2, false), 1e-9);
        assertEquals(0, CharacterFrames.oneShotOpacity(true, 8, played + CharacterFrames.DEATH_FADE + 0.01, false));
    }

    @Test
    void otherStripsEndWhenTheyHavePlayed() {
        assertEquals(1, CharacterFrames.oneShotOpacity(false, 12, 11 * FRAME, false));
        assertEquals(0, CharacterFrames.oneShotOpacity(false, 12, 12 * FRAME + 0.01, false));
    }

    @Test
    void reducedMotionShowsTheFallenPoseAndSkipsTheRest() {
        assertEquals(1, CharacterFrames.oneShotOpacity(true, 8, 0.1, true));
        assertEquals(0, CharacterFrames.oneShotOpacity(true, 8, CharacterFrames.STILL_DEATH + 0.01, true));
        assertEquals(0, CharacterFrames.oneShotOpacity(false, 8, 0.1, true), "no ability flourish");
        assertEquals(0, CharacterFrames.oneShotOpacity(true, 0, 0.1, false), "no frames, nothing to show");
    }

    @Test
    void onlyKnownStripsAreAccepted() {
        assertThrows(IllegalArgumentException.class, () -> new SpriteRenderer.Flourish(GameArt.GUARD, "dance", 1, 1, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new SpriteRenderer.Flourish(GameArt.GUARD, "death", 1, 1, Double.NaN));
    }

    @Test
    void onlyAnAbilityOrEjectionStandsInForItsOwnCharacter() {
        var crawler = new SpriteRenderer.Actor(GameArt.CRAWLER, 4, 3, List.of());
        var elsewhere = new SpriteRenderer.Actor(GameArt.GUARD, 5, 3, List.of());
        var ability = new SpriteRenderer.Flourish(GameArt.GUARD, "ability", 3, 3, 10);
        var death = new SpriteRenderer.Flourish(GameArt.CRAWLER, "death", 4, 3, 10);
        var possess = new SpriteRenderer.Flourish(GameArt.PARASITE, "possess", 4, 3, 10);
        assertFalse(ability.covers(crawler, 10.1, false), "another character");
        assertFalse(ability.covers(elsewhere, 10.1, false), "another tile");
        assertFalse(death.covers(crawler, 10.1, false), "a death never hides a living actor");
        assertFalse(possess.covers(crawler, 10.1, false), "a possession plays over the host");
        assertTrue(death.death() && !ability.death());
    }
}
