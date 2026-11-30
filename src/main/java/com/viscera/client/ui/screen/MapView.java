package com.viscera.client.ui.screen;

import com.viscera.client.ui.render.CanvasRenderer;
import com.viscera.client.ui.render.IsometricRenderer;
import com.viscera.client.ui.render.TopDownRenderer;
import com.viscera.client.ui.render.TopDownRenderer.Cell;

import java.util.List;

/**
 * How tiles map to pixels in the chosen view, so the game screen can centre
 * the camera and turn mouse clicks into tiles in both views.
 *
 * <p>Isometric numbers match {@link IsometricRenderer}: a 64×32 diamond per
 * tile and walls raised 24 px, with tile (x, y) centred at
 * {@code ((rows + x − y) × 32, (x + y) × 16 + 40)}.</p>
 */
final class MapView {

    private static final int TILE = TopDownRenderer.TILE_SIZE;
    private static final int HALF_W = 32;
    private static final int HALF_H = 16;
    private static final int WALL_HEIGHT = 24;

    private final boolean isometric;
    private final int columns;
    private final int rows;

    private MapView(boolean isometric, int columns, int rows) {
        this.isometric = isometric;
        this.columns = columns;
        this.rows = rows;
    }

    static MapView of(boolean isometric, int columns, int rows) {
        return new MapView(isometric, columns, rows);
    }

    boolean isometric() {
        return isometric;
    }

    int columns() {
        return columns;
    }

    int rows() {
        return rows;
    }

    /** Builds the matching renderer for the visible cells. */
    CanvasRenderer renderer(List<Cell> cells) {
        return renderer(cells, "hospital");
    }

    /** Builds the matching renderer for the visible cells with a floor tile theme. */
    CanvasRenderer renderer(List<Cell> cells, String theme) {
        return isometric ? new IsometricRenderer(columns, rows, cells, theme)
                : new TopDownRenderer(columns, rows, cells, theme);
    }

    double pixelWidth() {
        return isometric ? (double) (columns + rows) * HALF_W : (double) columns * TILE;
    }

    double pixelHeight() {
        return isometric ? (double) (columns + rows) * HALF_H + WALL_HEIGHT : (double) rows * TILE;
    }

    /** Horizontal centre of a tile in map pixels. */
    double centerX(int x, int y) {
        return isometric ? (double) (rows + x - y) * HALF_W : (x + 0.5) * TILE;
    }

    /** Vertical centre of a tile's floor in map pixels. */
    double centerY(int x, int y) {
        return isometric ? (double) (x + y) * HALF_H + WALL_HEIGHT + HALF_H : (y + 0.5) * TILE;
    }

    /**
     * The tile under a point in map pixels. In the isometric view the point
     * is turned back into grid coordinates and rounded, which picks the
     * diamond the point is inside.
     *
     * @return {x, y}; may be outside the map
     */
    int[] tileAt(double mapX, double mapY) {
        if (!isometric) {
            return new int[]{(int) Math.floor(mapX / TILE), (int) Math.floor(mapY / TILE)};
        }
        double u = mapX / HALF_W - rows;                    // x - y
        double v = (mapY - WALL_HEIGHT - HALF_H) / HALF_H;  // x + y
        return new int[]{(int) Math.round((u + v) / 2), (int) Math.round((v - u) / 2)};
    }
}
