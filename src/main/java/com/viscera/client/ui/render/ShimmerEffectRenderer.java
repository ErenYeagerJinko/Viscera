package com.viscera.client.ui.render;

import com.viscera.client.ui.Theme;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;

/** Reuses two transparent tile outlines for the animated and reduced-motion views. */
public final class ShimmerEffectRenderer {
    private final Image solid;
    private final Image dashed;

    /** Builds the two isometric outlines on the JavaFX thread. */
    public ShimmerEffectRenderer() {
        Canvas tile = new Canvas(64, 32);
        GraphicsContext gc = tile.getGraphicsContext2D();
        gc.setStroke(Color.web(Theme.SHIMMER));
        gc.setLineWidth(2);
        SnapshotParameters transparent = new SnapshotParameters();
        transparent.setFill(Color.TRANSPARENT);
        outline(gc);
        solid = tile.snapshot(transparent, null);
        gc.clearRect(0, 0, tile.getWidth(), tile.getHeight());
        gc.setLineDashes(4, 3);
        outline(gc);
        dashed = tile.snapshot(transparent, null);
    }

    private static void outline(GraphicsContext gc) {
        gc.strokePolygon(new double[]{32, 61, 32, 3}, new double[]{2, 16, 30, 16}, 4);
    }

    Image frame(boolean reducedMotion) { return reducedMotion ? dashed : solid; }

    /** Average opacity of a belief outline. Most of a fresh floor is believed, so it stays faint. */
    static final double BASE_ALPHA = 0.30;
    /** How far the opacity breathes either side of {@link #BASE_ALPHA}. */
    static final double PULSE = 0.12;
    /** Seconds per breath. Slower than a flicker so a screen full of beliefs stays calm. */
    static final double CYCLE_SECONDS = 1.6;
    /** Phase offset per tile diagonal, kept small: neighbours drift together instead of rippling. */
    static final double PHASE_STEP = 0.12;
    /** Fixed opacity of the dashed outlines under reduced motion. */
    static final double STATIC_ALPHA = 0.45;

    static double alpha(double seconds, int phase, boolean reducedMotion) {
        if (reducedMotion) {
            return STATIC_ALPHA;
        }
        return BASE_ALPHA + PULSE * Math.sin(2 * Math.PI * seconds / CYCLE_SECONDS + phase * PHASE_STEP);
    }
}

