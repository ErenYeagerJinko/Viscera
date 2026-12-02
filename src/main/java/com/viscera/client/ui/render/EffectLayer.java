package com.viscera.client.ui.render;

import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

/**
 * Effects that play over the map after a turn: the effects pack's bursts (a kill, a possession,
 * a caught lie, a host's ability) and floating damage numbers. They are told once, with a start
 * time, and play out on the rendering clock in both views.
 */
public final class EffectLayer {

    /** A burst from the effects pack centred on a tile.
     * @param effect the pack's effect name, for example {@code damage} or {@code possession}
     * @param x column
     * @param y row
     * @param started when it began, on the rendering clock
     */
    public record Burst(String effect, int x, int y, double started) {
        /** Checks the effect name and the start time. */
        public Burst {
            if (!SIZES.containsKey(effect)) {
                throw new IllegalArgumentException("Unknown effect: " + effect);
            }
            if (!Double.isFinite(started)) {
                throw new IllegalArgumentException("A burst needs a finite start time");
            }
        }
    }

    /** A number that floats up from a tile: damage dealt or taken, or life healed.
     * @param amount the change in life; negative for damage
     * @param player true when it happened to the player's host
     * @param x column
     * @param y row
     * @param started when it began, on the rendering clock
     */
    public record Popup(int amount, boolean player, int x, int y, double started) {
        /** Checks the start time. */
        public Popup {
            if (!Double.isFinite(started)) {
                throw new IllegalArgumentException("A popup needs a finite start time");
            }
        }

        /** The text shown, with its sign, so the meaning never rests on colour.
         * @return for example {@code -6} or {@code +4}
         */
        public String text() {
            return amount > 0 ? "+" + amount : String.valueOf(amount);
        }
    }

    /** Burst playback speed. */
    static final double BURST_FPS = 16;
    /** How long a number floats before it is gone. */
    static final double POPUP_SECONDS = 0.9;
    /** How far a number rises, in tiles. */
    static final double POPUP_RISE = 0.7;

    /** How big each burst is drawn, in tiles across. */
    private static final Map<String, Double> SIZES = Map.of(
            "damage", 1.3, "bomber_explosion", 2.4, "possession", 1.9, "lie_caught", 1.5,
            "brace", 1.5, "echo_pulse", 2.6, "flare", 1.9, "mend", 1.4, "seismic_slam", 3.0);
    private static final Map<String, Image[]> FRAMES = new HashMap<>();
    private static final Color HURT = Color.web("#E8553D");
    private static final Color DEALT = Color.web("#E7D96B");
    private static final Color HEALED = Color.web("#8FE38A");

    private EffectLayer() {
    }

    /** Which frame of a burst to show, or -1 once it has played.
     * @param count number of frames
     * @param elapsed seconds since it started
     * @return a frame index, or -1
     */
    static int burstIndex(int count, double elapsed) {
        if (elapsed < 0 || count == 0) {
            return -1;
        }
        int index = (int) Math.floor(elapsed * BURST_FPS);
        return index < count ? index : -1;
    }

    /** How far a number has risen, as a share of {@link #POPUP_RISE}: it eases out, quick then slow.
     * Under reduced motion it stays where it appeared.
     * @param elapsed seconds since it started
     * @param reducedMotion whether motion is reduced
     * @return 0 to 1
     */
    static double popupRise(double elapsed, boolean reducedMotion) {
        if (reducedMotion) {
            return 0;
        }
        double t = Math.clamp(elapsed / POPUP_SECONDS, 0, 1);
        return 1 - (1 - t) * (1 - t);
    }

    /** How solid a number is: fully there, then fading over its last third.
     * @param elapsed seconds since it started
     * @return 0 to 1
     */
    static double popupAlpha(double elapsed) {
        if (elapsed < 0 || elapsed >= POPUP_SECONDS) {
            return 0;
        }
        double fadeFrom = POPUP_SECONDS * 2 / 3;
        return elapsed < fadeFrom ? 1 : 1 - (elapsed - fadeFrom) / (POPUP_SECONDS - fadeFrom);
    }

    /** Whether an effect started at this time is surely over and can be dropped.
     * @param started its start on the rendering clock
     * @param now the rendering clock
     * @return true when it no longer shows
     */
    public static boolean over(double started, double now) {
        return now - started > 2;
    }

    /** Loads a burst's frames ahead of use. Call on the JavaFX thread.
     * @param effect the effect name
     */
    static void preload(String effect) {
        frames(effect);
    }

    /** Draws a burst centred on a point; under reduced motion bursts don't play.
     * @param gc destination
     * @param burst the burst
     * @param cx centre on screen
     * @param cy centre on screen
     * @param tile how wide a tile is on screen
     * @param now the rendering clock
     * @param reducedMotion whether motion is reduced
     */
    static void drawBurst(GraphicsContext gc, Burst burst, double cx, double cy, double tile, double now,
                          boolean reducedMotion) {
        if (reducedMotion) {
            return;
        }
        if ("seismic_slam".equals(burst.effect())) {
            double elapsed = now - burst.started();
            double duration = 0.55;
            if (elapsed < 0 || elapsed > duration) {
                return;
            }
            double t = elapsed / duration;
            double maxRadius = tile * 1.5;
            double r = tile * 0.4 + (maxRadius - tile * 0.4) * t;
            gc.save();
            gc.setGlobalAlpha(1.0 - t);
            gc.setStroke(Color.web("#7DE3D1"));
            gc.setLineWidth(Math.max(2.0, tile * 0.1));
            gc.strokeOval(cx - r, cy - r, r * 2, r * 2);
            gc.setStroke(Color.web("#E7D96B"));
            gc.setLineWidth(Math.max(1.5, tile * 0.06));
            gc.strokeRect(cx - tile * 1.5, cy - tile * 1.5, tile * 3.0, tile * 3.0);
            gc.restore();
            return;
        }
        Image[] frames = frames(burst.effect());
        int index = burstIndex(frames.length, now - burst.started());
        if (index < 0) {
            return;
        }
        Image image = frames[index];
        double w = tile * SIZES.get(burst.effect());
        double h = w * image.getHeight() / image.getWidth();
        boolean smooth = gc.isImageSmoothing();
        gc.setImageSmoothing(true);
        gc.drawImage(image, cx - w / 2, cy - h / 2, w, h);
        gc.setImageSmoothing(smooth);
    }

    /** Draws a floating number above a point.
     * @param gc destination
     * @param popup the number
     * @param cx where it starts, on screen
     * @param cy where it starts, on screen
     * @param tile how wide a tile is on screen
     * @param now the rendering clock
     * @param reducedMotion whether motion is reduced
     */
    static void drawPopup(GraphicsContext gc, Popup popup, double cx, double cy, double tile, double now,
                          boolean reducedMotion) {
        double elapsed = now - popup.started();
        double alpha = popupAlpha(elapsed);
        if (alpha <= 0) {
            return;
        }
        double y = cy - tile * POPUP_RISE * popupRise(elapsed, reducedMotion);
        gc.save();
        gc.setGlobalAlpha(alpha);
        gc.setFont(Font.font("System", FontWeight.BOLD, tile * 0.42));
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setLineWidth(Math.max(1.5, tile * 0.08));
        gc.setStroke(Color.BLACK);
        gc.strokeText(popup.text(), cx, y);
        gc.setFill(popup.amount() > 0 ? HEALED : popup.player() ? HURT : DEALT);
        gc.fillText(popup.text(), cx, y);
        gc.restore();
    }

    private static Image[] frames(String effect) {
        return FRAMES.computeIfAbsent(effect, name -> {
            if (name.equals("possession")) {
                return slice("/effects/effects_possession-burst.png");
            }
            String folder = switch (name) {
                case "lie_caught" -> "caught_lies";
                case "damage" -> "take_damage";
                default -> name;
            };
            List<Image> list = new ArrayList<>();
            for (int i = 1; i <= 32; i++) {
                URL url = com.viscera.client.ui.ResourceLoader.url(EffectLayer.class,
                        String.format("/effects/%s/%s_%02d.png", folder, folder, i));
                if (url == null) {
                    continue;
                }
                Image image = new Image(url.toExternalForm());
                if (image.isError()) {
                    continue;
                }
                list.add(image);
            }
            return list.toArray(new Image[0]);
        });
    }

    /** Cuts a sheet of square frames laid out in one row. */
    private static Image[] slice(String path) {
        URL url = com.viscera.client.ui.ResourceLoader.url(EffectLayer.class, path);
        if (url == null) {
            return new Image[0];
        }
        Image sheet = new Image(url.toExternalForm());
        int size = (int) sheet.getHeight();
        if (sheet.isError() || size == 0) {
            return new Image[0];
        }
        Image[] frames = new Image[(int) sheet.getWidth() / size];
        for (int i = 0; i < frames.length; i++) {
            frames[i] = new WritableImage(sheet.getPixelReader(), i * size, 0, size, size);
        }
        return frames;
    }
}
