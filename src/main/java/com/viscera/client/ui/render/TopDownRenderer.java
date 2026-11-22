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

    private final Image base;
    private final boolean[][] occupied;
    private final SpriteRenderer sprites = new SpriteRenderer();
    private final List<Cell> beliefs = new ArrayList<>();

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
        double width = gc.getCanvas().getWidth(), height = gc.getCanvas().getHeight();
        double visibleWidth = Math.min(width, base.getWidth() - x);
        double visibleHeight = Math.min(height, base.getHeight() - y);
        if (visibleWidth < width || visibleHeight < height) {
            gc.setFill(VOID);
            gc.fillRect(0, 0, width, height);
        }
        gc.translate(-x, -y);
        if (visibleWidth > 0 && visibleHeight > 0) {
            gc.drawImage(base, x, y, visibleWidth, visibleHeight, x, y, visibleWidth, visibleHeight);
        }
        gc.save();
        double right = x + gc.getCanvas().getWidth(), bottom = y + gc.getCanvas().getHeight();
        gc.setStroke(SHIMMER);
        gc.setLineWidth(2);
        if (reducedMotion) gc.setLineDashes(4, 3);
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
