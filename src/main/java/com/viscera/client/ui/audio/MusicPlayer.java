package com.viscera.client.ui.audio;

import com.viscera.client.ui.state.ClientSettings;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.util.Duration;

/** Owns one streamed music track and releases it when the screen changes. */
public final class MusicPlayer {
    private static MediaPlayer player;
    private static String current;
    private static boolean paused;
    private static final java.util.Set<String> failed = new java.util.HashSet<>();
    private static final Timeline VOLUME = new Timeline(new KeyFrame(Duration.millis(100), e -> updateVolume()));
    private MusicPlayer() { }

    /** Starts a looping track, keeping the current position if it is already playing.
     * @param track filename without extension under audio/background
     */
    public static void play(String track) {
        if (!javafx.application.Platform.isFxApplicationThread()) return;
        if (track.equals(current) && player != null) return;
        if (failed.contains(track)) { stop(); return; }
        stop();
        var url = MusicPlayer.class.getResource("/audio/playback/background/" + track + ".mp3");
        if (url == null) url = MusicPlayer.class.getResource("/audio/background/" + track + ".mp3");
        if (url == null) return;
        try {
            player = new MediaPlayer(new Media(url.toExternalForm()));
            current = track;
            player.setCycleCount(MediaPlayer.INDEFINITE);
            MediaPlayer created = player;
            player.setOnError(() -> {
                failed.add(track);
                if (player == created) stop();
            });
            updateVolume();
            VOLUME.setCycleCount(Timeline.INDEFINITE);
            VOLUME.play();
            player.play();
        } catch (RuntimeException | LinkageError ex) { failed.add(track); stop(); }
    }

    private static void updateVolume() {
        if (player != null) {
            var settings = ClientSettings.shared();
            if (settings.masterVolume() == 0 || settings.sfxVolume() == 0) SoundEffects.stop();
            player.setVolume(settings.masterVolume() * settings.musicVolume() * 0.55);
        }
    }

    /** Pauses or resumes the current music with gameplay.
     * @param value whether gameplay is paused
     */
    public static void setPaused(boolean value) {
        paused = value;
        if (player != null) { if (paused) player.pause(); else player.play(); }
    }

    /** Releases the media player and volume timer. */
    public static void stop() {
        VOLUME.stop();
        if (player != null) { player.dispose(); player = null; }
        current = null;
        paused = false;
    }
}
