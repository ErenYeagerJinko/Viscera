package com.viscera.client.ui.audio;

import com.viscera.client.ui.ResourceLoader;
import com.viscera.client.ui.state.ClientSettings;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.util.Duration;

/** Streams original team MP3s through JavaFX, with live soundtrack selection. */
public final class MusicPlayer {
    private static final double MUSIC_GAIN = 0.55;
    static final double DUCK_FACTOR = 0.65;
    private static MediaPlayer player;
    private static String current;
    private static String requested;
    private static boolean paused;
    private static int retries;
    private static long duckUntilMillis;
    private static final java.util.Set<String> failed = new java.util.HashSet<>();
    private static final Timeline UPDATE = new Timeline(new KeyFrame(Duration.millis(100), e -> update()));
    private static final PauseTransition LOAD_TIMEOUT = new PauseTransition(Duration.seconds(10));
    private MusicPlayer() { }

    /** Selects the automatic context track, respecting the player's override.
     * @param track original filename without extension under audio/background
     */
    public static void play(String track) {
        if (!javafx.application.Platform.isFxApplicationThread()) return;
        requested = track;
        UPDATE.setCycleCount(Timeline.INDEFINITE);
        UPDATE.play();
        update();
    }

    static String selectedTrack(String context, String choice) {
        return "automatic".equals(choice) ? context : choice;
    }

    static double targetVolume(ClientSettings settings, long nowMillis) {
        double duck = nowMillis < duckUntilMillis ? DUCK_FACTOR : 1.0;
        return settings.masterVolume() * settings.musicVolume() * MUSIC_GAIN * duck;
    }

    /** Temporarily restricts BGM volume to 65% while an in-game sound effect plays, without muting it. */
    public static void duck(int durationMillis) {
        if (durationMillis <= 0) return;
        long until = System.currentTimeMillis() + durationMillis;
        if (until > duckUntilMillis) {
            duckUntilMillis = until;
        }
        if (player != null) {
            player.setVolume(targetVolume(ClientSettings.shared(), System.currentTimeMillis()));
        }
    }

    private static void update() {
        var settings = ClientSettings.shared();
        String wanted = selectedTrack(requested, settings.musicTrack());
        if (wanted == null) return;
        if (!wanted.equals(current)) {
            retries = 0;
            start(wanted);
        }
        if (settings.masterVolume() == 0 || settings.sfxVolume() == 0) SoundEffects.stop();
        if (player != null) player.setVolume(targetVolume(settings, System.currentTimeMillis()));
    }

    private static void release() {
        LOAD_TIMEOUT.stop();
        if (player != null) { player.dispose(); player = null; }
    }

    private static void start(String track) {
        release();
        current = track;
        if (failed.contains(track)) return;
        var url = ResourceLoader.url(MusicPlayer.class, "/audio/background/" + track + ".mp3");
        if (url == null) return;
        try {
            Media media = new Media(url.toExternalForm());
            MediaPlayer created = new MediaPlayer(media);
            player = created;
            created.setCycleCount(MediaPlayer.INDEFINITE);
            created.setVolume(targetVolume(ClientSettings.shared(), System.currentTimeMillis()));
            Runnable failure = () -> {
                if (player != created) return;
                release();
                if (retries++ == 0) {
                    // Dispose first and retry on the next JavaFX pulse.
                    javafx.application.Platform.runLater(() -> {
                        if (track.equals(current) && player == null) start(track);
                    });
                } else {
                    failed.add(track);
                    System.getLogger(MusicPlayer.class.getName()).log(System.Logger.Level.WARNING,
                            "Unable to load music track: " + track);
                }
            };
            media.setOnError(failure);
            created.setOnError(failure);
            LOAD_TIMEOUT.setOnFinished(e -> failure.run());
            LOAD_TIMEOUT.playFromStart();
            created.setOnReady(() -> {
                if (player != created) return;
                LOAD_TIMEOUT.stop();
                if (!paused) created.play();
            });
        } catch (RuntimeException | LinkageError ex) {
            failed.add(track);
            release();
        }
    }

    /** Pauses or resumes the current music with gameplay.
     * @param value whether gameplay is paused
     */
    public static void setPaused(boolean value) {
        paused = value;
        if (player != null) { if (paused) player.pause(); else player.play(); }
    }

    /** Releases native playback and timers when the screen or application closes. */
    public static void stop() {
        UPDATE.stop();
        release();
        current = null;
        requested = null;
        paused = false;
    }
}
