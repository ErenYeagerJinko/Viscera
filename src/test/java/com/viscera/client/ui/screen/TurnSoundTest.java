package com.viscera.client.ui.screen;

import com.viscera.client.ui.audio.SoundEffects.Sound;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** A turn makes one sound, the one that matters most. */
class TurnSoundTest {

    @Test
    void theMostImportantEventIsHeard() {
        assertEquals(Sound.DEATH, GamePlayScreen.soundFor(true, false, true, false, false, true, true, false, true));
        assertEquals(Sound.FLOOR_CLEAR, GamePlayScreen.soundFor(false, true, true, false, false, false, false, false, true));
        assertEquals(Sound.LIE, GamePlayScreen.soundFor(false, false, true, true, true, true, true, true, true));
        assertEquals(Sound.POSSESS, GamePlayScreen.soundFor(false, false, false, true, true, false, false, false, true));
        assertEquals(Sound.KILL, GamePlayScreen.soundFor(false, false, false, false, true, true, true, false, true));
        assertEquals(Sound.HURT, GamePlayScreen.soundFor(false, false, false, false, false, true, true, false, true));
        assertEquals(Sound.HIT, GamePlayScreen.soundFor(false, false, false, false, false, false, true, false, true));
        assertEquals(Sound.BUMP, GamePlayScreen.soundFor(false, false, false, false, false, false, false, true, false));
        assertEquals(Sound.STEP, GamePlayScreen.soundFor(false, false, false, false, false, false, false, false, true));
    }

    @Test
    void nothingHappeningIsSilent() {
        assertNull(GamePlayScreen.soundFor(false, false, false, false, false, false, false, false, false));
    }
}
