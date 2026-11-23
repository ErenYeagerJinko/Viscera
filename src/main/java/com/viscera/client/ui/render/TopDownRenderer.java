package com.viscera.client.ui.render;

import com.viscera.client.ui.Theme;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;

/** Draws a player's visible terrain at 32 pixels per tile. Construct on the JavaFX thread. */
public final class TopDownRenderer implements CanvasRenderer {
    /** Side of a square map tile in logical pixels. */
    public static final int TILE_SIZE = 32;
    private static final Color VOID = Color.web(Theme.VOID);
    private static final Color SHIMMER = Color.web(Theme.SHIMMER);

    /** Terrain symbols that can appear in the client's map. Omitted cells are unknown. */
    public enum Terrain {
        /** Walkable ground. */
        FLOOR(GameArt.FLOOR),
        /** A wall. */
        WALL(GameArt.WALL),
        /** An exit door. */
        EXIT(GameArt.EXIT),
        /** Spikes. */
        SPIKES(GameArt.SPIKES),
        /** Poison vent. */
        POISON_VENT(GameArt.POISON_VENT),
        /** Deep water. */
        DEEP_WATER(GameArt.DEEP_WATER),
        /** Unidentified danger. */
        CAUTION(GameArt.CAUTION);

        final GameArt art;
        Terrain(GameArt art) {
            this.art = art;
        }
    }

    /**
     * One visible cell. Believed hazards share the same caution symbol.
     * @param x column
     * @param y row
     * @param terrain visible terrain
     * @param believed whether the host's information is unverified
     */
    public record Cell(int x, int y, Terrain terrain, boolean believed) {
        /** Normalizes unverified hazards before the renderer receives the cell. */
        public Cell {
            java.util.Objects.requireNonNull(terrain);
            if (believed && (terrain == Terrain.SPIKES || terrain == Terrain.POISON_VENT || terrain == Terrain.DEEP_WATER)) {
                terrain = Terrain.CAUTION;
            }
        }
    }

    private static final Color HC_WHITE = Color.WHITE;
    private static final Color HC_YELLOW = Color.web("#FFFF00");
    private static final Color HC_WALL_FILL = Color.web("#1C1C1C");
    private static final Color HC_GRID = Color.web("#3A3A3A");

    private final Image base;
    private final boolean[][] occupied;
    private final SpriteRenderer sprites = new SpriteRenderer();
    private final List<Cell> beliefs = new ArrayList<>();
    private final List<Cell> cells;
    private final int columns;
    private final int rows;
    private Image highContrastBase;
    private boolean highContrast;

    /**
     * Builds the terrain layer once for this visible floor revision.
     * @param width columns
     * @param height rows
     * @param cells visible cells with distinct, in-bounds positions
     */
    public TopDownRenderer(int width, int height, List<Cell> cells) {
        if (width < 1 || height < 1) {
            throw new IllegalArgumentException("Floor dimensions must be positive");
        }
        this.cells = List.copyOf(cells);
        this.columns = width;
        this.rows = height;
        Canvas layer = new Canvas(Math.multiplyExact(width, TILE_SIZE), Math.multiplyExact(height, TILE_SIZE));
        GraphicsContext gc = layer.getGraphicsContext2D();
        gc.setImageSmoothing(false);
        gc.setFill(VOID);
        gc.fillRect(0, 0, layer.getWidth(), layer.getHeight());
        occupied = new boolean[height][width];
        EnumMap<GameArt, Image> images = new EnumMap<>(GameArt.class);
        for (Cell cell : cells) {
            int x = cell.x(), y = cell.y();
            if (x < 0 || x >= width || y < 0 || y >= height || occupied[y][x]) {
                throw new IllegalArgumentException("Invalid or duplicate cell at " + x + ", " + y);
            }
            occupied[y][x] = true;
            int left = x * TILE_SIZE, top = y * TILE_SIZE;
            Image tile = images.computeIfAbsent(cell.terrain().art, GameArt::load);
            if (cell.terrain() == Terrain.CAUTION) {
                gc.drawImage(images.computeIfAbsent(GameArt.FLOOR, GameArt::load), left, top, TILE_SIZE, TILE_SIZE);
                gc.drawImage(tile, left + 5, top + 5, TILE_SIZE - 10, TILE_SIZE - 10);
            } else {
                gc.drawImage(tile, left, top, TILE_SIZE, TILE_SIZE);
            }
            if (cell.believed()) {
                beliefs.add(cell);
            }
        }
        base = layer.snapshot(null, null);
    }

    /** Switches the high-contrast look. Its terrain layer is built the first time it is needed.
     * @param on true for white and yellow outlines on black
     */
    @Override
    public void setHighContrast(boolean on) {
        highContrast = on;
        if (on && highContrastBase == null) {
            highContrastBase = buildHighContrastLayer();
        }
    }

    /** Draws every tile as shape-coded outlines on black, so colour is never the only cue. */
    private Image buildHighContrastLayer() {
        Canvas layer = new Canvas((double) columns * TILE_SIZE, (double) rows * TILE_SIZE);
        GraphicsContext gc = layer.getGraphicsContext2D();
        gc.setFill(Color.BLACK);
        gc.fillRect(0, 0, layer.getWidth(), layer.getHeight());
        for (Cell cell : cells) {
            double left = cell.x() * TILE_SIZE;
            double top = cell.y() * TILE_SIZE;
            double s = TILE_SIZE;
            switch (cell.terrain()) {
                case WALL -> {
                    gc.setFill(HC_WALL_FILL);
                    gc.fillRect(left, top, s, s);
                    gc.setStroke(HC_WHITE);
                    gc.setLineWidth(2);
                    gc.strokeRect(left + 1, top + 1, s - 2, s - 2);
                }
                case FLOOR -> {
                    gc.setStroke(HC_GRID);
                    gc.setLineWidth(1);
                    gc.strokeRect(left + 0.5, top + 0.5, s - 1, s - 1);
                }
                case EXIT -> {
                    gc.setStroke(HC_YELLOW);
                    gc.setLineWidth(3);
                    gc.strokeRect(left + 2, top + 2, s - 4, s - 4);
                    gc.strokeArc(left + 9, top + 7, s - 18, s - 10, 0, 180, javafx.scene.shape.ArcType.OPEN);
                    gc.strokeLine(left + 9, top + 12, left + 9, top + s - 4);
                    gc.strokeLine(left + s - 9, top + 12, left + s - 9, top + s - 4);
                }
                case SPIKES -> {
                    gc.setStroke(HC_YELLOW);
                    gc.setLineWidth(2);
                    for (int i = 0; i < 3; i++) {
                        double bx = left + 4 + i * 8;
                        gc.strokePolygon(new double[]{bx, bx + 4, bx + 8},
                                new double[]{top + s - 6, top + 8, top + s - 6}, 3);
                    }
                }
                case POISON_VENT -> {
                    gc.setStroke(HC_YELLOW);
                    gc.setLineWidth(2);
                    gc.strokeOval(left + 6, top + 6, s - 12, s - 12);
                    gc.setFill(HC_YELLOW);
                    gc.fillOval(left + s / 2 - 2, top + s / 2 - 2, 4, 4);
                    gc.fillOval(left + 10, top + 10, 3, 3);
                    gc.fillOval(left + s - 13, top + s - 13, 3, 3);
                }
                case DEEP_WATER -> {
                    gc.setStroke(HC_YELLOW);
                    gc.setLineWidth(2);
                    for (int row = 0; row < 3; row++) {
                        double wy = top + 9 + row * 7;
                        gc.strokePolyline(new double[]{left + 4, left + 10, left + 16, left + 22, left + 28},
                                new double[]{wy, wy - 3, wy, wy - 3, wy}, 5);
                    }
                }
                case CAUTION -> {
                    gc.setStroke(HC_YELLOW);
                    gc.setLineWidth(2);
                    gc.setLineDashes(3, 3);
                    gc.strokePolygon(new double[]{left + s / 2, left + s - 3, left + s / 2, left + 3},
                            new double[]{top + 3, top + s / 2, top + s - 3, top + s / 2}, 4);
                    gc.setLineDashes((double[]) null);
                    gc.setFill(HC_YELLOW);
                    gc.setFont(javafx.scene.text.Font.font(null, javafx.scene.text.FontWeight.BOLD, 14));
                    gc.setTextAlign(javafx.scene.text.TextAlignment.CENTER);
                    gc.setTextBaseline(javafx.geometry.VPos.CENTER);
                    gc.fillText("?", left + s / 2, top + s / 2);
                }
                default -> { }
            }
        }
        return layer.snapshot(null, null);
    }

    /** Replaces the visible actors and their telegraphs without rebuilding terrain.
     * @param actors current visible actors in drawing order
     */
    public void setActors(List<SpriteRenderer.Actor> actors) {
        sprites.setActors(actors);
    }

    /**
     * Paints the cached map and the belief outlines at the current time.
     * @param gc destination context
     * @param seconds elapsed animation time
     * @param reducedMotion use static dashed outlines
     */
    public void render(GraphicsContext gc, double seconds, boolean reducedMotion) {
        renderAt(gc, seconds, reducedMotion, 0, 0);
    }

    /** Renders the current camera viewport at native tile scale.
     * @param gc viewport canvas context
     * @param seconds elapsed animation time
     * @param reducedMotion draw static belief markers
     * @param camera current scroll position
     */
    public void render(GraphicsContext gc, double seconds, boolean reducedMotion, Camera2D camera) {
        renderAt(gc, seconds, reducedMotion, Math.round(camera.x()), Math.round(camera.y()));
    }

    private void renderAt(GraphicsContext gc, double seconds, boolean reducedMotion, double x, double y) {
        gc.save();
        Image terrain = highContrast && highContrastBase != null ? highContrastBase : base;
        double width = gc.getCanvas().getWidth(), height = gc.getCanvas().getHeight();
        double visibleWidth = Math.min(width, terrain.getWidth() - x);
        double visibleHeight = Math.min(height, terrain.getHeight() - y);
        if (visibleWidth < width || visibleHeight < height) {
            gc.setFill(highContrast ? Color.BLACK : VOID);
            gc.fillRect(0, 0, width, height);
        }
        gc.translate(-x, -y);
        if (visibleWidth > 0 && visibleHeight > 0) {
            gc.drawImage(terrain, x, y, visibleWidth, visibleHeight, x, y, visibleWidth, visibleHeight);
        }
        gc.save();
        double right = x + gc.getCanvas().getWidth(), bottom = y + gc.getCanvas().getHeight();
        // believed tiles: shimmering cyan normally, white dashes in high contrast
        gc.setStroke(highContrast ? HC_WHITE : SHIMMER);
        gc.setLineWidth(2);
        if (reducedMotion || highContrast) gc.setLineDashes(4, 3);
        for (int i = 0; i < beliefs.size(); i++) {
            Cell cell = beliefs.get(i);
            int left = cell.x() * TILE_SIZE, top = cell.y() * TILE_SIZE;
            if (left >= right || top >= bottom || left + TILE_SIZE <= x || top + TILE_SIZE <= y) continue;
            gc.setGlobalAlpha(ShimmerEffectRenderer.alpha(seconds, cell.x() + cell.y(), reducedMotion));
            gc.strokeRect(left + 2, top + 2, TILE_SIZE - 4, TILE_SIZE - 4);
        }
        gc.restore();
        sprites.draw(gc, occupied, seconds, reducedMotion);
        gc.restore();
    }
}
