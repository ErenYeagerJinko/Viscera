package com.viscera.client.ui.render;

import com.viscera.client.ui.render.TopDownRenderer.Cell;
import com.viscera.client.ui.render.TopDownRenderer.Terrain;
import java.util.List;
import javafx.geometry.VPos;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

/**
 * Helps the player find their way, drawn over the map in screen pixels: pointers at the edge of
 * the view toward things that are off screen (the exit, a host to jump into) and a small map of
 * what the host remembers. Everything comes from what the client was told, so it shows nothing
 * the player couldn't know.
 */
public final class Wayfinding {

    /** Size of one tile on the minimap, in screen pixels. */
    public static final int MINI_TILE = 4;
    private static final Color MINI_FLOOR = Color.web("#6B5A66");
    private static final Color MINI_WALL = Color.web("#241C29");
    private static final Color MINI_EXIT = Color.web("#7DE3D1");
    private static final Color MINI_DANGER = Color.web("#E8553D");
    private static final Color PARASITE = Color.web("#E7D96B");

    private Wayfinding() {
    }

    /**
     * Where a pointer toward an off-screen target goes: on a rectangle inset from the view's
     * edges, along the line from the view's centre to the target.
     *
     * @param width  view width
     * @param height view height
     * @param tx     target x in view coordinates (may be outside the view)
     * @param ty     target y in view coordinates
     * @param inset  distance of the pointer from the edges
     * @return {x, y, angle in radians}, or null when the target is already in view
     */
    public static double[] edgePoint(double width, double height, double tx, double ty, double inset) {
        if (tx >= inset && tx <= width - inset && ty >= inset && ty <= height - inset) {
            return null;
        }
        double cx = width / 2, cy = height / 2;
        double dx = tx - cx, dy = ty - cy;
        if (dx == 0 && dy == 0) {
            return null;
        }
        double halfW = Math.max(1, cx - inset), halfH = Math.max(1, cy - inset);
        double scale = Math.min(dx == 0 ? Double.MAX_VALUE : halfW / Math.abs(dx),
                dy == 0 ? Double.MAX_VALUE : halfH / Math.abs(dy));
        return new double[]{cx + dx * scale, cy + dy * scale, Math.atan2(dy, dx)};
    }

    /**
     * Draws a pointer: a filled arrowhead toward the target and a small label beside it. The
     * label carries the meaning, so the colour is only a second cue.
     *
     * @param gc    destination, in screen pixels
     * @param at    the pointer's place and angle, from {@link #edgePoint}
     * @param label what it points at, for example "Exit 12"
     * @param color its colour
     */
    public static void drawPointer(GraphicsContext gc, double[] at, String label, Color color) {
        double x = at[0], y = at[1], a = at[2];
        gc.save();
        gc.setFill(Color.rgb(11, 10, 15, 0.85));
        gc.fillOval(x - 17, y - 17, 34, 34);
        gc.setStroke(color);
        gc.setLineWidth(2);
        gc.strokeOval(x - 17, y - 17, 34, 34);
        gc.setFill(color);
        double[][] arrow = arrowhead(x, y, a);
        gc.fillPolygon(arrow[0], arrow[1], 3);
        gc.restore();

        // the label sits on the side of the pointer facing the middle of the view
        gc.save();
        gc.setFont(Font.font("System", FontWeight.BOLD, 13));
        gc.setTextBaseline(VPos.CENTER);
        boolean left = Math.cos(a) > 0;
        gc.setTextAlign(left ? TextAlignment.RIGHT : TextAlignment.LEFT);
        double lx = x + (left ? -24 : 24);
        double ly = y + (Math.abs(Math.sin(a)) > 0.9 ? (Math.sin(a) > 0 ? -24 : 24) : 0);
        if (Math.abs(Math.sin(a)) > 0.9) {
            gc.setTextAlign(TextAlignment.CENTER);
            lx = x;
        }
        gc.setLineWidth(3);
        gc.setStroke(Color.rgb(11, 10, 15, 0.9));
        gc.strokeText(label, lx, ly);
        gc.setFill(color);
        gc.fillText(label, lx, ly);
        gc.restore();
    }

    /**
     * The pointer's arrowhead: a long, plain triangle whose tip stays clearly the furthest point
     * at any angle, turned to face the target.
     *
     * @param x centre x
     * @param y centre y
     * @param a angle toward the target, in radians (0 is right, a quarter turn is down)
     * @return {xs, ys} of the tip and the two back corners
     */
    static double[][] arrowhead(double x, double y, double a) {
        double[] px = {14, -6, -6}, py = {0, -5, 5};
        double cos = Math.cos(a), sin = Math.sin(a);
        double[] xs = new double[3], ys = new double[3];
        for (int i = 0; i < 3; i++) {
            xs[i] = x + px[i] * cos - py[i] * sin;
            ys[i] = y + px[i] * sin + py[i] * cos;
        }
        return new double[][]{xs, ys};
    }

    /**
     * Straight-line distance in whole tiles, for pointer labels.
     *
     * @param fromX column
     * @param fromY row
     * @param toX   column
     * @param toY   row
     * @return the rounded distance
     */
    public static int tiles(int fromX, int fromY, int toX, int toY) {
        return (int) Math.round(Math.hypot(toX - fromX, toY - fromY));
    }

    /**
     * The minimap's picture of the remembered floor: walls dark, ground light, the exit in teal
     * and believed dangers in red. Built when the map changes, not every frame.
     *
     * @param columns floor width in tiles
     * @param rows    floor height in tiles
     * @param cells   the tiles the client knows
     * @return the image, {@link #MINI_TILE} pixels a tile
     */
    public static WritableImage minimap(int columns, int rows, List<Cell> cells) {
        WritableImage image = new WritableImage(Math.max(1, columns * MINI_TILE), Math.max(1, rows * MINI_TILE));
        PixelWriter out = image.getPixelWriter();
        for (Cell c : cells) {
            if (c.x() < 0 || c.y() < 0 || c.x() >= columns || c.y() >= rows) {
                continue;
            }
            Color color = switch (c.terrain()) {
                case WALL -> MINI_WALL;
                case EXIT -> MINI_EXIT;
                case SPIKES, POISON_VENT, DEEP_WATER, CAUTION -> MINI_DANGER;
                default -> MINI_FLOOR;
            };
            if (c.believed() && c.terrain() != Terrain.EXIT) {
                color = color.interpolate(MINI_WALL, 0.35); // memory is drawn a little fainter than sight
            }
            for (int y = 0; y < MINI_TILE; y++) {
                for (int x = 0; x < MINI_TILE; x++) {
                    out.setColor(c.x() * MINI_TILE + x, c.y() * MINI_TILE + y, color);
                }
            }
        }
        return image;
    }

    /**
     * Draws the minimap with a frame, the part of the floor on screen, remembered hosts and the
     * player.
     *
     * @param gc      destination, in screen pixels
     * @param image   the picture from {@link #minimap}
     * @param x       left edge on screen
     * @param y       top edge on screen
     * @param player  the player's tile {column, row}
     * @param hosts   remembered empty hosts, as {column, row}
     * @param visible the tiles on screen {minColumn, minRow, maxColumn, maxRow}, or null
     */
    public static void drawMinimap(GraphicsContext gc, WritableImage image, double x, double y, int[] player,
                                   List<int[]> hosts, double[] visible) {
        double w = image.getWidth(), h = image.getHeight();
        gc.save();
        gc.setFill(Color.rgb(11, 10, 15, 0.82));
        gc.fillRoundRect(x - 6, y - 6, w + 12, h + 12, 12, 12);
        gc.setStroke(Color.web("#31263A"));
        gc.setLineWidth(1);
        gc.strokeRoundRect(x - 6, y - 6, w + 12, h + 12, 12, 12);
        gc.setImageSmoothing(false);
        gc.drawImage(image, x, y);
        if (visible != null) {
            gc.setStroke(Color.rgb(230, 225, 234, 0.55));
            gc.strokeRect(x + visible[0] * MINI_TILE, y + visible[1] * MINI_TILE,
                    (visible[2] - visible[0]) * MINI_TILE, (visible[3] - visible[1]) * MINI_TILE);
        }
        // hosts are rings, the player a filled dot and the exit a square, so shape tells them apart
        gc.setStroke(PARASITE);
        gc.setLineWidth(1.5);
        for (int[] host : hosts) {
            gc.strokeOval(x + host[0] * MINI_TILE - 1.5, y + host[1] * MINI_TILE - 1.5, MINI_TILE + 3, MINI_TILE + 3);
        }
        if (player != null) {
            gc.setFill(PARASITE);
            gc.fillOval(x + player[0] * MINI_TILE - 2, y + player[1] * MINI_TILE - 2, MINI_TILE + 4, MINI_TILE + 4);
            gc.setStroke(Color.BLACK);
            gc.strokeOval(x + player[0] * MINI_TILE - 2, y + player[1] * MINI_TILE - 2, MINI_TILE + 4, MINI_TILE + 4);
        }
        gc.restore();
    }

    /**
     * The zoom that fits a box of the map into the view, never closer than the normal zoom and
     * never so far that tiles become unreadable.
     *
     * @param viewW  view width in screen pixels
     * @param viewH  view height in screen pixels
     * @param boxW   box width in map pixels
     * @param boxH   box height in map pixels
     * @param normal the usual zoom
     * @return the zoom to use
     */
    public static double fitZoom(double viewW, double viewH, double boxW, double boxH, double normal) {
        if (viewW <= 0 || viewH <= 0 || boxW <= 0 || boxH <= 0) {
            return normal;
        }
        return Math.clamp(Math.min(viewW / boxW, viewH / boxH), 0.45, normal);
    }
}
