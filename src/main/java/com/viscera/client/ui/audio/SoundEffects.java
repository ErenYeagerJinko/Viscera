package com.viscera.client.ui.audio;

import com.viscera.client.ui.state.ClientSettings;
import javafx.scene.media.AudioClip;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

/**
 * Plays the team's effects, with synthesized fallbacks for missing core cues.
 * All playback calls belong on the JavaFX application thread.
 */
public final class SoundEffects {

    /** The events that make a sound. */
    public enum Sound {
        /** A plain step. */
        STEP,
        /** Walking into a wall. */
        BUMP,
        /** The player's attack lands. */
        HIT,
        /** The player's body takes damage. */
        HURT,
        /** An enemy dies. */
        KILL,
        /** The parasite takes over a host. */
        POSSESS,
        /** The host's memory was caught lying. */
        LIE,
        /** The true map is shown (preview or recall). */
        REVEAL,
        /** A floor is cleared. */
        FLOOR_CLEAR,
        /** The run is lost. */
        DEATH
    }

    /** Sample rate of the generated sounds, in Hz. */
    static final int RATE = 22_050;

    private static final Map<Sound, AudioClip> CLIPS = new EnumMap<>(Sound.class);
    private static final java.util.Set<Sound> FAILED_CORE = java.util.EnumSet.noneOf(Sound.class);
    private static final Map<String, AudioClip> PACK = new java.util.HashMap<>();
    private static final Map<AudioClip, javafx.animation.PauseTransition> STOPS = new java.util.HashMap<>();
    private static final java.util.Set<String> FAILED = new java.util.HashSet<>();

    /**
     * Plays a supplied effect when present.
     * @param path path below audio/mainGame
     */
    public static void playPack(String path) {
        double volume = ClientSettings.shared().masterVolume() * ClientSettings.shared().sfxVolume();
        if (volume <= 0 || FAILED.contains(path)) return;
        if (path.endsWith(".ogg")) { play(Sound.STEP); return; }
        var url = resource(path);
        if (url == null) return;
        try {
            AudioClip clip = PACK.computeIfAbsent(path, key -> new AudioClip(url.toExternalForm()));
            if (!clip.isPlaying()) {
                int millis = durationMillis(path);
                MusicPlayer.duck(millis);
                clip.play(volume * (path.contains("step_") || path.contains("slither") ? 0.25 : 0.75));
                cutAfter(clip, millis);
            }
        } catch (RuntimeException | LinkageError ex) { FAILED.add(path); }
    }

    private static java.net.URL resource(String path) {
        return com.viscera.client.ui.ResourceLoader.url(SoundEffects.class, "/audio/mainGame/" + path);
    }

    static int durationMillis(String path) {
        if (path.contains("step_") || path.contains("slither")) return 160;
        if (path.contains("preview_tick") || path.contains("/ui_")) return 120;
        if (path.contains("hit_") || path.contains("attack_melee_swing")) return 450;
        return path.contains("stinger") ? 3000 : 1400;
    }

    private static void cutAfter(AudioClip clip, int millis) {
        var previous = STOPS.remove(clip);
        if (previous != null) previous.stop();
        javafx.animation.PauseTransition cut = new javafx.animation.PauseTransition(javafx.util.Duration.millis(millis));
        cut.setOnFinished(event -> { clip.stop(); STOPS.remove(clip); });
        STOPS.put(clip, cut);
        cut.play();
    }

    /** Stops all effects on exit or screen changes. */
    public static void stop() {
        STOPS.values().forEach(javafx.animation.PauseTransition::stop);
        STOPS.clear();
        CLIPS.values().forEach(AudioClip::stop);
        PACK.values().forEach(AudioClip::stop);
    }

    private SoundEffects() {
    }

    /**
     * Plays a sound at the volume chosen in Settings. Safe to call often: it does nothing when
     * the volume is zero or audio isn't available.
     *
     * @param sound the sound to play
     */
    public static void play(Sound sound) {
        ClientSettings settings = ClientSettings.shared();
        double volume = settings.masterVolume() * settings.sfxVolume() * level(sound);
        if (FAILED_CORE.contains(sound) || volume <= 0) {
            return;
        }
        try {
            AudioClip clip = CLIPS.computeIfAbsent(sound, SoundEffects::load);
            if (clip.isPlaying()) return;
            int millis = sound == Sound.STEP ? 160 :
                    sound == Sound.DEATH || sound == Sound.FLOOR_CLEAR ? 3000 : 1400;
            MusicPlayer.duck(millis);
            clip.play(Math.min(1, volume));
            cutAfter(clip, millis);
        } catch (RuntimeException | LinkageError ex) {
            FAILED_CORE.add(sound); // a failed decoder must not disable unrelated effects
        }
    }

    /** Quieter for the sounds heard all the time, so steps don't tire the ear. */
    static double level(Sound sound) {
        return switch (sound) {
            case STEP -> 0.25;
            case BUMP -> 0.5;
            default -> 0.85;
        };
    }

    private static AudioClip load(Sound sound) {
        var resource = resource(switch (sound) {
            case STEP -> "hosts/step_light.mp3";
            case BUMP -> "combat/hit_armor.mp3";
            case HIT -> "combat/hit_flesh.wav";
            case HURT -> "hosts/guard_grunt.wav";
            case KILL -> "combat/enemy_death_generic.mp3";
            case POSSESS -> "parasite/parasite_possess.mp3";
            case LIE -> "belief/lie_caught.mp3";
            case REVEAL -> "belief/preview_start.mp3";
            case FLOOR_CLEAR -> "progression/floor_clear_stinger.wav";
            case DEATH -> "progression/game_over_stinger.mp3";
        });
        if (resource != null) return new AudioClip(resource.toExternalForm());
        try {
            Path file = Files.createTempFile("viscera-" + sound.name().toLowerCase(java.util.Locale.ROOT), ".wav");
            file.toFile().deleteOnExit();
            Files.write(file, wav(samples(sound)));
            return new AudioClip(file.toUri().toString());
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    /**
     * The samples of one sound: 16-bit mono at {@link #RATE}. The same sound is always the
     * same samples.
     *
     * @param sound the sound
     * @return its samples
     */
    static short[] samples(Sound sound) {
        Random noise = new Random(sound.ordinal());
        return switch (sound) {
            case STEP -> render(0.05, t -> noise(noise) * 0.5 * decay(t, 0.05));
            case BUMP -> render(0.09, t -> tone(t, 90) * decay(t, 0.09));
            case HIT -> render(0.12, t -> (noise(noise) * 0.6 + tone(t, 180) * 0.4) * decay(t, 0.12));
            case HURT -> render(0.18, t -> square(t, 120 - 200 * t) * 0.6 * decay(t, 0.18));
            case KILL -> render(0.30, t -> (tone(t, 330 - 500 * t) * 0.6 + noise(noise) * 0.3) * decay(t, 0.30));
            case POSSESS -> render(0.35, t -> tone(t, 220 + 900 * t) * 0.7 * envelope(t, 0.35));
            case LIE -> render(0.40, t -> (square(t, 70) * 0.5 + tone(t, 73) * 0.4) * envelope(t, 0.40));
            case REVEAL -> render(0.45, t -> (tone(t, 660) * 0.4 + tone(t, 990) * 0.3) * envelope(t, 0.45));
            case FLOOR_CLEAR -> render(0.70, t -> tone(t, t < 0.18 ? 523 : t < 0.36 ? 659 : 784) * 0.6
                    * envelope(t, 0.70));
            case DEATH -> render(0.90, t -> (tone(t, 200 - 150 * t) * 0.6 + noise(noise) * 0.15) * decay(t, 0.90));
        };
    }

    private interface Wave {
        double at(double seconds);
    }

    private static short[] render(double seconds, Wave wave) {
        short[] out = new short[(int) (seconds * RATE)];
        for (int i = 0; i < out.length; i++) {
            double v = Math.max(-1, Math.min(1, wave.at((double) i / RATE)));
            out[i] = (short) Math.round(v * 0.8 * Short.MAX_VALUE);
        }
        return out;
    }

    private static double tone(double t, double hz) {
        return Math.sin(2 * Math.PI * hz * t);
    }

    private static double square(double t, double hz) {
        return Math.signum(tone(t, hz));
    }

    private static double noise(Random random) {
        return random.nextDouble() * 2 - 1;
    }

    /** Falls from full to silent over the sound's length. */
    private static double decay(double t, double length) {
        return Math.pow(Math.max(0, 1 - t / length), 2);
    }

    /** A quick rise, then a fall to silent at the end, so nothing clicks. */
    private static double envelope(double t, double length) {
        return Math.min(1, t / 0.01) * Math.max(0, 1 - t / length);
    }

    /**
     * Wraps samples in a WAV file (PCM, 16-bit, mono).
     *
     * @param samples the samples
     * @return the bytes of the file
     */
    static byte[] wav(short[] samples) {
        int data = samples.length * 2;
        ByteBuffer b = ByteBuffer.allocate(44 + data).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes(java.nio.charset.StandardCharsets.US_ASCII)).putInt(36 + data)
                .put("WAVE".getBytes(java.nio.charset.StandardCharsets.US_ASCII))
                .put("fmt ".getBytes(java.nio.charset.StandardCharsets.US_ASCII)).putInt(16)
                .putShort((short) 1).putShort((short) 1).putInt(RATE).putInt(RATE * 2)
                .putShort((short) 2).putShort((short) 16)
                .put("data".getBytes(java.nio.charset.StandardCharsets.US_ASCII)).putInt(data);
        for (short s : samples) {
            b.putShort(s);
        }
        return b.array();
    }
}
