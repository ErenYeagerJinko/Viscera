package com.viscera.client.ui.render;

import com.viscera.client.ui.Theme;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.paint.Color;

/**
 * The look of the host's memory versus what the parasite has seen for itself.
 * Believed tiles are drawn faded, cool and grainy, like an unreliable memory;
 * verified tiles keep their full colour. The shimmer colour only marks the edge
 * of what is known. Every believed tile gets the same treatment, so the look
 * never tells a lie apart from an honest memory.
 */
final class MemoryLook {

    /** Hue shift towards cool blue for remembered tiles. */
    static final double HUE = 0.55;
    /** Remembered tiles lose most of their colour. */
    static final double SATURATION = -0.8;
    /** Remembered walls sink further than floors, so the remembered layout stays readable. */
    static final double WALL_BRIGHTNESS = -0.55;
    /** Remembered floors stay light enough to read paths. */
    static final double FLOOR_BRIGHTNESS = -0.18;
    /** Grain specks per tile. */
    static final int GRAIN = 14;
    /** Seconds for a tile to cross-fade when it is verified or forgotten (GDD preview fade-out 300 ms). */
    static final double FADE_SECONDS = 0.3;
    /** Seconds the lie-caught crack stays on the tile (GDD lie banner 1.5 s). */
    static final double LIE_SECONDS = 1.5;
    /** Seconds the lie-caught shockwave takes to spread. */
    static final double RING_SECONDS = 0.5;
    /** Seconds the shards of a false memory fly apart. */
    static final double SHARD_SECONDS = 0.6;
    /** Radius, in tiles, of the soft light around the parasite. */
    static final double LIGHT_TILES = 8;
    /** How dark the edge of the light gets. */
    static final double LIGHT_EDGE_ALPHA = 0.38;

    static final Color EDGE = Color.web(Theme.SHIMMER);
    static final Color DANGER = Color.web(Theme.DANGER);
    static final Color WARM = Color.rgb(255, 243, 214);
    private static final Color GRAIN_LIGHT = Color.rgb(255, 255, 255, 0.07);
    private static final Color GRAIN_DARK = Color.rgb(0, 0, 0, 0.16);
    private static final Color COOL_FILM = Color.rgb(20, 30, 45, 0.12);
    private static final ColorAdjust WALL_MEMORY = new ColorAdjust(HUE, SATURATION, WALL_BRIGHTNESS, 0);
    private static final ColorAdjust FLOOR_MEMORY = new ColorAdjust(HUE, SATURATION, FLOOR_BRIGHTNESS, 0.08);

    private MemoryLook() {
    }

    /** The colour treatment for a remembered tile. */
    static ColorAdjust adjust(boolean wall) {
        return wall ? WALL_MEMORY : FLOOR_MEMORY;
    }

    /**
     * Bakes grain into one remembered tile. The pattern comes from the tile's
     * position, so it is the same every time the layer is rebuilt and doesn't crawl.
     */
    static void grain(GraphicsContext gc, double left, double top, double size, int x, int y) {
        long seed = x * 73_856_093L ^ y * 19_349_663L;
        for (int i = 0; i < GRAIN; i++) {
            seed = seed * 6_364_136_223_846_793_005L + 1_442_695_040_888_963_407L;
            int bits = (int) (seed >>> 33);
            gc.setFill((bits & 1) == 0 ? GRAIN_LIGHT : GRAIN_DARK);
            gc.fillRect(left + Math.floorMod(bits >> 1, (int) size - 1), top + Math.floorMod(bits >> 9, (int) size - 1),
                    1 + ((bits >> 17) & 1), 1);
        }
        gc.setFill(COOL_FILM);
        gc.fillRect(left, top, size, size);
    }

    /** Opacity of the edge-of-certainty glow: a slow breath, steady under reduced motion. */
    static double edgeAlpha(double seconds, boolean reducedMotion) {
        return reducedMotion ? 0.7 : 0.62 + 0.18 * Math.sin(2 * Math.PI * seconds / ShimmerEffectRenderer.CYCLE_SECONDS);
    }

    /**
     * Draws a caught lie on a tile: the false memory breaks into shards that fly
     * apart, cracks spread, and the tile is outlined in the danger colour.
     * Under reduced motion only the still outline and cracks are drawn.
     *
     * @param gc        destination, in map pixels
     * @param memory    the old terrain layer that still shows the false memory
     * @param left      tile left edge
     * @param top       tile top edge
     * @param size      tile size
     * @param age       seconds since the lie was caught
     * @param reducedMotion no motion or flash
     */
    static void crack(GraphicsContext gc, javafx.scene.image.Image memory, double left, double top, double size,
                      double age, boolean reducedMotion) {
        if (age < 0 || age > LIE_SECONDS) {
            return;
        }
        double fade = age > LIE_SECONDS - 0.4 ? (LIE_SECONDS - age) / 0.4 : 1;
        double cx = left + size / 2, cy = top + size / 2, half = size / 2;
        gc.save();
        if (!reducedMotion && age < SHARD_SECONDS && memory != null) {
            double t = age / SHARD_SECONDS;
            double push = 4 + 14 * t;
            gc.setGlobalAlpha(1 - t);
            for (int q = 0; q < 4; q++) {
                int qx = q & 1, qy = q >> 1;
                double dx = (qx == 0 ? -1 : 1) * push, dy = (qy == 0 ? -1 : 1) * push;
                double z = TopDownRenderer.ZOOM; // the old layer was baked zoomed in
                gc.drawImage(memory, (left + qx * half) * z, (top + qy * half) * z, half * z, half * z,
                        left + qx * half + dx, top + qy * half + dy, half * (1 - 0.3 * t), half * (1 - 0.3 * t));
            }
            if (age < 0.2) {
                // a quick colour split as the memory breaks
                gc.setGlobalAlpha(0.35 * (1 - age / 0.2));
                gc.setFill(Color.rgb(255, 59, 59));
                gc.fillRect(left - 3, top, size, size);
                gc.setFill(Color.rgb(59, 232, 255));
                gc.fillRect(left + 3, top, size, size);
            }
        }
        if (!reducedMotion && age < RING_SECONDS) {
            // a shockwave that reads from across the screen, even with the host standing on the tile
            double t = age / RING_SECONDS;
            double radius = size * (0.5 + 1.8 * t);
            gc.setGlobalAlpha(0.85 * (1 - t));
            gc.setStroke(DANGER);
            gc.setLineWidth(3 * (1 - t) + 1);
            gc.strokeOval(cx - radius, cy - radius, radius * 2, radius * 2);
        }
        gc.setGlobalAlpha(fade);
        gc.setStroke(Color.WHITE);
        gc.setLineWidth(1.6);
        double r = half - 2;
        gc.strokeLine(cx, cy, cx - r * 0.55, cy - r * 0.35);
        gc.strokeLine(cx - r * 0.55, cy - r * 0.35, cx - r, cy - r * 0.85);
        gc.strokeLine(cx, cy, cx + r * 0.5, cy - r * 0.25);
        gc.strokeLine(cx + r * 0.5, cy - r * 0.25, cx + r * 0.9, cy - r * 0.8);
        gc.strokeLine(cx, cy, cx - r * 0.4, cy + r * 0.45);
        gc.strokeLine(cx - r * 0.4, cy + r * 0.45, cx - r * 0.85, cy + r * 0.95);
        gc.strokeLine(cx, cy, cx + r * 0.55, cy + r * 0.4);
        gc.strokeLine(cx + r * 0.55, cy + r * 0.4, cx + r * 0.95, cy + r * 0.75);
        gc.setStroke(DANGER);
        gc.setLineWidth(2.5);
        gc.strokeRect(left + 1.25, top + 1.25, size - 2.5, size - 2.5);
        gc.restore();
    }
}
