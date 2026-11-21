package com.viscera.client.ui.render;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

/**
 * High-contrast map symbols from the game design document. Each outline has
 * a distinct shape even when the display is monochrome.
 */
public enum MapGlyph {
    /** The parasite's teardrop. */
    PARASITE,
    /** A square-topped shield. */
    GUARD(5, 4, 27, 4, 27, 18, 23, 24, 16, 29, 9, 24, 5, 18),
    /** A winged triangle. */
    BAT(2, 7, 12, 12, 16, 7, 20, 12, 30, 7, 25, 20, 20, 18, 16, 27, 12, 18, 7, 20),
    /** A circle with an eye dot. */
    SCOUT,
    /** A medical cross. */
    MEDIC(12, 4, 20, 4, 20, 12, 28, 12, 28, 20, 20, 20, 20, 28, 12, 28, 12, 20, 4, 20, 4, 12, 12, 12),
    /** A diamond with legs. */
    CRAWLER(16, 5, 24, 15, 16, 26, 8, 15),
    /** An octagon with a sight cone. */
    SENTRY(8, 8, 16, 8, 21, 13, 21, 20, 16, 25, 8, 25, 3, 20, 3, 13),
    /** A round bomb with a fuse. */
    BOMBER,
    /** An arrowhead. */
    HUNTER(16, 3, 28, 27, 16, 21, 4, 27),
    /** A crowned hexagon. */
    WARDEN(9, 12, 23, 12, 28, 19, 23, 27, 9, 27, 4, 19),
    /** Upward-pointing spikes. */
    SPIKES(3, 26, 7, 12, 11, 23, 16, 5, 21, 23, 25, 12, 29, 26),
    /** A gas vent ring and three dots. */
    POISON_VENT,
    /** Three waves. */
    DEEP_WATER,
    /** An arched door. */
    EXIT,
    /** A question mark inside a dashed diamond for an unverified tile. */
    CAUTION(16, 2, 30, 16, 16, 30, 2, 16);

    private static final double DESIGN_SIZE = 32;
    private static final double[] DASHES = {4, 3};
    private static final double[] SOLID = {};
    private final double[] outlineX;
    private final double[] outlineY;

    MapGlyph(double... vertices) {
        int count = vertices.length / 2;
        outlineX = new double[count];
        outlineY = new double[count];
        for (int i = 0; i < count; i++) {
            outlineX[i] = vertices[2 * i];
            outlineY[i] = vertices[2 * i + 1];
        }
    }

    /**
     * Draws this symbol on a black square at the given canvas position.
     *
     * @param gc destination canvas context
     * @param x left edge of the tile
     * @param y top edge of the tile
     * @param size side length of the square, in canvas units
     */
    public void draw(GraphicsContext gc, double x, double y, double size) {
        if (size <= 0) {
            return;
        }
        gc.save();
        try {
            gc.translate(x, y);
            gc.scale(size / DESIGN_SIZE, size / DESIGN_SIZE);
            gc.setFill(Color.BLACK);
            gc.fillRect(0, 0, DESIGN_SIZE, DESIGN_SIZE);
            Color ink = this == PARASITE || this == CAUTION ? Color.YELLOW : Color.WHITE;
            gc.setStroke(ink);
            gc.setFill(ink);
            gc.setLineWidth(2.25);
            gc.setLineJoin(StrokeLineJoin.ROUND);
            gc.setLineCap(StrokeLineCap.ROUND);
            gc.setLineDashes(this == CAUTION ? DASHES : SOLID);
            gc.setLineDashOffset(0);
            if (outlineX.length > 0) {
                gc.strokePolygon(outlineX, outlineY, outlineX.length);
            }
            drawDetails(gc);
        } finally {
            gc.restore();
        }
    }

    private void drawDetails(GraphicsContext gc) {
        switch (this) {
            case PARASITE -> {
                gc.beginPath();
                gc.moveTo(16, 3);
                gc.bezierCurveTo(14, 11, 6, 15, 7, 21);
                gc.bezierCurveTo(8, 31, 24, 31, 25, 21);
                gc.bezierCurveTo(26, 15, 18, 11, 16, 3);
                gc.closePath();
                gc.stroke();
            }
            case SCOUT -> {
                gc.strokeOval(4, 4, 24, 24);
                gc.strokeOval(8, 12, 16, 8);
                gc.fillOval(14, 14, 4, 4);
            }
            case CRAWLER -> {
                for (int y = 10; y <= 19; y += 9) {
                    gc.strokeLine(11, y + 2, 6, y);
                    gc.strokeLine(6, y, 2, y + 5);
                    gc.strokeLine(21, y + 2, 26, y);
                    gc.strokeLine(26, y, 30, y + 5);
                }
            }
            case SENTRY -> {
                gc.strokeLine(21, 16, 29, 10);
                gc.strokeLine(21, 16, 29, 22);
            }
            case BOMBER -> {
                gc.strokeOval(4, 10, 21, 19);
                gc.beginPath();
                gc.moveTo(17, 10);
                gc.quadraticCurveTo(17, 3, 22, 6);
                gc.quadraticCurveTo(26, 8, 27, 3);
                gc.stroke();
            }
            case WARDEN -> {
                gc.beginPath();
                gc.moveTo(9, 12);
                gc.lineTo(6, 4);
                gc.lineTo(13, 8);
                gc.lineTo(16, 2);
                gc.lineTo(19, 8);
                gc.lineTo(26, 4);
                gc.lineTo(23, 12);
                gc.stroke();
            }
            case POISON_VENT -> {
                gc.strokeOval(4, 4, 24, 24);
                gc.fillOval(14, 9, 4, 4);
                gc.fillOval(9, 17, 4, 4);
                gc.fillOval(19, 17, 4, 4);
            }
            case DEEP_WATER -> {
                for (int y = 8; y <= 24; y += 8) {
                    gc.beginPath();
                    gc.moveTo(3, y);
                    gc.quadraticCurveTo(8, y - 5, 15, y);
                    gc.quadraticCurveTo(22, y + 5, 29, y);
                    gc.stroke();
                }
            }
            case EXIT -> {
                gc.beginPath();
                gc.moveTo(6, 28);
                gc.lineTo(6, 15);
                gc.bezierCurveTo(6, 1, 26, 1, 26, 15);
                gc.lineTo(26, 28);
                gc.closePath();
                gc.stroke();
                gc.fillOval(20, 17, 3, 3);
            }
            case CAUTION -> {
                gc.setLineDashes(SOLID);
                gc.beginPath();
                gc.moveTo(12, 13);
                gc.bezierCurveTo(12, 7, 21, 7, 21, 13);
                gc.bezierCurveTo(21, 16, 16, 16, 16, 19);
                gc.stroke();
                gc.fillOval(14.5, 21, 3, 3);
            }
            case GUARD, BAT, MEDIC, HUNTER, SPIKES -> {
                // The outline is the complete symbol.
            }
        }
    }
}
