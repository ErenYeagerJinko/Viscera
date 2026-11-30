package com.viscera.client.ui.component;

import com.viscera.client.ui.Theme;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

/**
 * Banners shown over the map: the lie-caught warning and the recall
 * countdown. Lets mouse clicks through to the map underneath.
 */
public final class BeliefOverlay extends StackPane {

    /** How long the lie-caught banner stays (GDD). */
    public static final Duration LIE_BANNER = Duration.millis(1500);
    /** How long the lie-caught banner shakes (GDD). */
    public static final Duration SHAKE = Duration.millis(200);

    private final Label banner = new Label();
    private PauseTransition hideLater;
    private Timeline countdown;

    /**
     * Creates the overlay with no banner showing.
     */
    public BeliefOverlay() {
        setMouseTransparent(true);
        setPickOnBounds(false);
        banner.setVisible(false);
        banner.setPadding(new Insets(9, 22, 9, 22));
        banner.setWrapText(true);
        banner.setMaxWidth(420);
        StackPane.setAlignment(banner, Pos.TOP_CENTER);
        StackPane.setMargin(banner, new Insets(16, 0, 0, 0));
        getChildren().add(banner);
    }

    /**
     * Shows the lie-caught banner for 1.5 s, with a short shake unless
     * reduced motion is on.
     *
     * @param lies          lies caught on this host
     * @param liesToEject   lies needed to eject
     * @param reducedMotion true to skip the shake
     */
    public void showLieCaught(int lies, int liesToEject, boolean reducedMotion) {
        if (countdown != null && countdown.getStatus() == Animation.Status.RUNNING) {
            // the true map is up and its countdown must finish, or the screen would wait forever;
            // the lie still shows in the log and on the HUD
            return;
        }
        StackPane.setAlignment(banner, Pos.TOP_CENTER);
        StackPane.setMargin(banner, new Insets(60, 0, 0, 0));
        show("⚠ Your host lied!  (" + GameHud.lieProgress(lies, liesToEject) + ")", Theme.DANGER);
        if (!reducedMotion) {
            TranslateTransition shake = new TranslateTransition(SHAKE.divide(4), banner);
            shake.setFromX(-8);
            shake.setToX(8);
            shake.setAutoReverse(true);
            shake.setCycleCount(4);
            shake.setOnFinished(e -> banner.setTranslateX(0));
            shake.play();
        }
        hideAfter(LIE_BANNER, null);
    }

    /**
     * Shows a countdown while the true map is visible, then hides it.
     *
     * @param title   for example "Recall"
     * @param seconds how long the true map is shown
     * @param onDone  called when the time is up
     */
    public void showTrueMap(String title, int seconds, Runnable onDone) {
        stopCountdown();
        StackPane.setAlignment(banner, Pos.CENTER);
        StackPane.setMargin(banner, Insets.EMPTY);
        int[] left = {seconds};
        show("◉  " + title + ": true map for " + left[0] + " s", Theme.SHIMMER);
        countdown = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            left[0]--;
            if (left[0] > 0) com.viscera.client.ui.audio.SoundEffects.playPack("belief/preview_tick.mp3");
            banner.setText("◉  " + title + ": true map for " + left[0] + " s");
        }));
        countdown.setCycleCount(seconds);
        countdown.play();
        hideAfter(Duration.seconds(seconds), () -> {
            com.viscera.client.ui.audio.SoundEffects.playPack("belief/preview_snap.mp3");
            if (onDone != null) onDone.run();
        });
    }

    /**
     * Shows a message that stays until {@link #hide()} is called, for example
     * when the floor is cleared.
     *
     * @param text the message
     */
    public void showSticky(String text) {
        stopCountdown();
        StackPane.setAlignment(banner, Pos.TOP_CENTER);
        StackPane.setMargin(banner, new Insets(60, 0, 0, 0));
        show(text, Theme.PARASITE);
        if (hideLater != null) {
            hideLater.stop();
        }
    }

    /**
     * Hides any banner straight away.
     */
    public void hide() {
        stopCountdown();
        if (hideLater != null) {
            hideLater.stop();
        }
        banner.setVisible(false);
    }

    private void show(String text, String borderColor) {
        banner.setText(text);
        // a floating pill over the map: the outline colour says what kind of notice it is, the text says what
        banner.setStyle("-fx-background-color: rgba(21, 17, 26, 0.94); -fx-background-radius: 999px;"
                + " -fx-border-color: " + borderColor + "; -fx-border-radius: 999px; -fx-border-width: 1.5px;"
                + " -fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: " + Theme.TEXT + ";"
                + " -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.55), 18, 0.2, 0, 4);");
        banner.setTranslateX(0);
        banner.setVisible(true);
        setAccessibleText(text);
    }

    private void hideAfter(Duration delay, Runnable then) {
        if (hideLater != null) {
            hideLater.stop();
        }
        hideLater = new PauseTransition(delay);
        hideLater.setOnFinished(e -> {
            banner.setVisible(false);
            if (then != null) {
                then.run();
            }
        });
        hideLater.play();
    }

    /**
     * Whether a lie comes so soon after the last one that its banner is still
     * up. Then the text is updated but nothing shakes again, so a run of lies
     * doesn't rattle the screen on every step.
     *
     * @param secondsSinceLast seconds since the previous lie was caught
     * @return true if the previous lie's banner is still showing
     */
    public static boolean isRepeat(double secondsSinceLast) {
        return secondsSinceLast >= 0 && secondsSinceLast < LIE_BANNER.toSeconds();
    }

    private void stopCountdown() {
        if (countdown != null && countdown.getStatus() == Animation.Status.RUNNING) {
            countdown.stop();
        }
    }
}
