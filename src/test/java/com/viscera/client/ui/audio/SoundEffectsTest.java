package com.viscera.client.ui.audio;

import com.viscera.client.ui.audio.SoundEffects.Sound;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The generated sounds are real, short, quiet at the ends and wrapped in a valid WAV file. */
class SoundEffectsTest {

    @Test
    void everySoundHasShortAudibleSamples() {
        for (Sound sound : Sound.values()) {
            short[] s = SoundEffects.samples(sound);
            assertTrue(s.length > 0 && s.length <= SoundEffects.RATE, sound + " is at most a second long");
            int peak = 0;
            for (short v : s) {
                peak = Math.max(peak, Math.abs(v));
            }
            assertTrue(peak > 1000, sound + " can be heard");
            assertTrue(Math.abs(s[s.length - 1]) < 2000, sound + " ends quietly, without a click");
        }
    }

    @Test
    void theSameSoundIsAlwaysTheSame() {
        for (Sound sound : Sound.values()) {
            assertArrayEquals(SoundEffects.samples(sound), SoundEffects.samples(sound), sound.name());
        }
    }

    @Test
    void theWavHeaderDescribesTheSamples() {
        short[] samples = {0, 1000, -1000};
        ByteBuffer b = ByteBuffer.wrap(SoundEffects.wav(samples)).order(ByteOrder.LITTLE_ENDIAN);
        assertEquals("RIFF", ascii(b, 0));
        assertEquals("WAVE", ascii(b, 8));
        assertEquals(1, b.getShort(20), "PCM");
        assertEquals(1, b.getShort(22), "mono");
        assertEquals(SoundEffects.RATE, b.getInt(24));
        assertEquals(16, b.getShort(34), "16-bit");
        assertEquals(6, b.getInt(40), "data size");
        assertEquals(1000, b.getShort(46));
        assertEquals(50, b.capacity());
    }

    @Test
    void stepsAreQuieterThanEvents() {
        assertTrue(SoundEffects.level(Sound.STEP) < SoundEffects.level(Sound.HIT));
        assertTrue(SoundEffects.level(Sound.BUMP) < SoundEffects.level(Sound.LIE));
    }

    private static String ascii(ByteBuffer b, int at) {
        byte[] four = new byte[4];
        for (int i = 0; i < 4; i++) {
            four[i] = b.get(at + i);
        }
        return new String(four, StandardCharsets.US_ASCII);
    }
}
