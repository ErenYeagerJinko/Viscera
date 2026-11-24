package com.viscera.client.ui.render;

import com.viscera.client.ui.Theme;
import com.viscera.client.ui.render.TopDownRenderer.Cell;
import com.viscera.client.ui.render.TopDownRenderer.Terrain;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;

/** Draws 64 by 32 diamonds with upright sprites and 24-pixel wall faces. */
public final class IsometricRenderer implements CanvasRenderer {
    private static final int HALF_W = 32, HALF_H = 16, WALL_HEIGHT = 24;
    private static final Color VOID = Color.web(Theme.VOID);
    private final ShimmerEffectRenderer shimmer = new ShimmerEffectRenderer();
    private static final Color LEFT = Color.web(Theme.WALL), RIGHT = Color.web(Theme.WALL_TOP);
    private static final Color WARNING = Color.web("#ff9575");
    private final int height;
    private final Cell[][] grid;
    private final EnumMap<GameArt, Image> art = new EnumMap<>(GameArt.class);
    private static final Color HC_YELLOW = Color.web("#FFFF00");
    private final Band[] bands;
    private final double[] outlineX = new double[4];
    private final double[] outlineY = new double[4];
    private boolean highContrast;

    // Foreground terrain must cover sprites and overlays on the preceding diagonal.
    private static final class Band {
        Image terrain;
        int left;
        final List<Cell> beliefs = new ArrayList<>(); // believed tiles on the edge of what is known
        final List<Cell> allBeliefs = new ArrayList<>();
        final List<SpriteRenderer.Actor> actors = new ArrayList<>();
        final List<SpriteRenderer.Target> targets = new ArrayList<>();
    }

    /** Caches visible terrain by depth.
     * @param width floor columns
     * @param height floor rows
     * @param cells distinct visible tiles
     */
    public IsometricRenderer(int width, int height, List<Cell> cells) {
        if (width < 1 || height < 1) {
            throw new IllegalArgumentException("Floor dimensions must be positive");
        }
        this.height = height;
        grid = new Cell[height][width];
        for (Cell c : cells) {
            if (c.x() < 0 || c.y() < 0 || c.x() >= width || c.y() >= height || grid[c.y()][c.x()] != null) {
                throw new IllegalArgumentException("Invalid or duplicate tile: " + c);
            }
            grid[c.y()][c.x()] = c;
        }
        SnapshotParameters transparent = new SnapshotParameters();
        transparent.setFill(Color.TRANSPARENT);
        bands = new Band[width + height - 1];
        for (int depth = 0; depth < bands.length; depth++) {
            int first = Math.max(0, depth - height + 1), last = Math.min(width - 1, depth);
            Band band = new Band();
            bands[depth] = band;
            band.left = centerX(first, depth - first) - HALF_W;
            Canvas strip = new Canvas((last - first + 1) * 2 * HALF_W, WALL_HEIGHT + 2 * HALF_H);
            GraphicsContext gc = strip.getGraphicsContext2D();
            gc.setImageSmoothing(false);
            for (int x = first; x <= last; x++) {
                Cell cell = grid[depth - x][x];
                if (cell != null) {
                    tile(gc, cell.terrain(), centerX(x, depth - x) - band.left, cell.believed());
                    if (cell.believed()) {
                        band.allBeliefs.add(cell);
                        if (onEdge(cell)) band.beliefs.add(cell);
                    }
                }
            }
            band.terrain = strip.snapshot(transparent, null);
        }
    }

    /** Returns the full projected width in pixels.
     * @return map width
     */
    public int pixelWidth() { return (bands.length + 1) * HALF_W; }

    /** Returns the full projected height including the wall tops.
     * @return map height
     */
    public int pixelHeight() { return (bands.length + 1) * HALF_H + WALL_HEIGHT; }

    private int centerX(int x, int y) { return (height + x - y) * HALF_W; }

    /** A believed tile touching verified ground: where the shimmer belongs. */
    private boolean onEdge(Cell cell) {
        int[][] sides = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : sides) {
            int x = cell.x() + d[0], y = cell.y() + d[1];
            if (visible(x, y) && !grid[y][x].believed()) {
                return true;
            }
        }
        return false;
    }

    private void tile(GraphicsContext gc, Terrain terrain, int cx, boolean memory) {
        gc.save();
        if (memory) {
            // the host's memory: faded and cool, the same for every believed tile
            gc.setEffect(MemoryLook.adjust(terrain == Terrain.WALL));
        }
        tile(gc, terrain, cx);
        gc.restore();
    }

    private void tile(GraphicsContext gc, Terrain terrain, int cx) {
        boolean wall = terrain == Terrain.WALL;
        if (wall) {
            for (int side : new int[]{-1, 1}) {
                gc.setFill(side < 0 ? LEFT : RIGHT);
                gc.fillPolygon(new double[]{cx, cx + side * HALF_W, cx + side * HALF_W, cx},
                        new double[]{2 * HALF_H, HALF_H, HALF_H + WALL_HEIGHT, 2 * HALF_H + WALL_HEIGHT}, 4);
            }
        }
        gc.save();
        gc.transform(1, 0.5, -1, 0.5, cx, wall ? 0 : WALL_HEIGHT);
        boolean caution = terrain == Terrain.CAUTION;
        GameArt surface = caution ? GameArt.FLOOR : terrain.art;
        gc.drawImage(art.computeIfAbsent(surface, GameArt::load), 0, 0, 32, 32);
        gc.restore();
        if (caution) gc.drawImage(art.computeIfAbsent(GameArt.CAUTION, GameArt::load), cx - 10, WALL_HEIGHT + 6, 20, 20);
    }

    /** Switches the high-contrast look: walls outlined in white, the exit and hazards in yellow.
     * @param on true for high contrast
     */
    @Override
    public void setHighContrast(boolean on) {
        highContrast = on;
    }

    /** Outlines the important tiles of one diagonal band on top of their art. */
    private void outlineBand(GraphicsContext gc, int depth, int top) {
        int first = Math.max(0, depth - height + 1);
        int last = Math.min(grid[0].length - 1, depth);
        gc.save();
        gc.setLineWidth(2);
        for (int x = first; x <= last; x++) {
            Cell cell = grid[depth - x][x];
            if (cell == null || cell.terrain() == Terrain.FLOOR) {
                continue;
            }
            boolean wall = cell.terrain() == Terrain.WALL;
            gc.setStroke(wall ? Color.WHITE : HC_YELLOW);
            if (cell.terrain() == Terrain.CAUTION) {
                gc.setLineDashes(3, 3);
            }
            double cx = centerX(x, depth - x);
            double y0 = top + (wall ? 0 : WALL_HEIGHT);
            outlineX[0] = cx;
            outlineX[1] = cx + HALF_W;
            outlineX[2] = cx;
            outlineX[3] = cx - HALF_W;
            outlineY[0] = y0;
            outlineY[1] = y0 + HALF_H;
            outlineY[2] = y0 + 2 * HALF_H;
            outlineY[3] = y0 + HALF_H;
            gc.strokePolygon(outlineX, outlineY, 4);
            gc.setLineDashes((double[]) null);
        }
        gc.restore();
    }

    /** High contrast belief marker: a white dashed diamond instead of the cyan shimmer. */
    private void dashedBelief(GraphicsContext gc, double cx, double top) {
        outlineX[0] = cx;
        outlineX[1] = cx + HALF_W - 3;
        outlineX[2] = cx;
        outlineX[3] = cx - HALF_W + 3;
        outlineY[0] = top + 2;
        outlineY[1] = top + HALF_H;
        outlineY[2] = top + 2 * HALF_H - 2;
        outlineY[3] = top + HALF_H;
        gc.setStroke(Color.WHITE);
        gc.setLineWidth(2);
        gc.setLineDashes(4, 3);
        gc.strokePolygon(outlineX, outlineY, 4);
        gc.setLineDashes((double[]) null);
    }

    private boolean visible(int x, int y) {
        return y >= 0 && y < height && x >= 0 && x < grid[y].length && grid[y][x] != null;
    }

    @Override
    public void setActors(List<SpriteRenderer.Actor> actors) {
        for (Band b : bands) {
            b.actors.clear();
            b.targets.clear();
        }
        for (var actor : actors) {
            if (!visible(actor.x(), actor.y())) continue;
            art.computeIfAbsent(actor.frame(), GameArt::load);
            if (Double.isFinite(actor.hitAtSeconds())) art.computeIfAbsent(GameArt.HIT, GameArt::load);
            bands[actor.x() + actor.y()].actors.add(actor);
            var step = actor.step();
            if (step != null && visible(step.x(), step.y())) bands[step.x() + step.y()].actors.add(actor);
            for (var target : actor.targets()) {
                if (visible(target.x(), target.y())) bands[target.x() + target.y()].targets.add(target);
            }
        }
    }

    @Override
    public void render(GraphicsContext gc, double seconds, boolean reducedMotion, Camera2D camera) {
        gc.save();
        gc.setFill(highContrast ? Color.BLACK : VOID);
        gc.fillRect(0, 0, gc.getCanvas().getWidth(), gc.getCanvas().getHeight());
        gc.translate(-Math.round(camera.x()), -Math.round(camera.y()));
        gc.setImageSmoothing(false);
        for (int d = 0; d < bands.length; d++) {
            int top = d * HALF_H;
            if (top + WALL_HEIGHT + 2 * HALF_H < camera.y() || top > camera.y() + gc.getCanvas().getHeight()) continue;
            Band b = bands[d];
            double left = Math.max(b.left, Math.round(camera.x()));
            double right = Math.min(b.left + b.terrain.getWidth(), Math.round(camera.x()) + gc.getCanvas().getWidth());
            if (right <= left) continue;
            gc.drawImage(b.terrain, left - b.left, 0, right - left, b.terrain.getHeight(),
                    left, top, right - left, b.terrain.getHeight());
            int cy = top + WALL_HEIGHT + HALF_H;
            if (highContrast) {
                outlineBand(gc, d, top);
            }
            gc.setGlobalAlpha(ShimmerEffectRenderer.alpha(seconds, d, reducedMotion));
            List<Cell> marked = highContrast ? b.allBeliefs : b.beliefs;
            for (int i = 0; i < marked.size(); i++) {
                Cell cell = marked.get(i);
                int x = centerX(cell.x(), cell.y()) - HALF_W;
                if (x + 2 * HALF_W > left && x < right) {
                    int y = cy - HALF_H - (cell.terrain() == Terrain.WALL ? WALL_HEIGHT : 0);
                    if (highContrast) {
                        dashedBelief(gc, x + HALF_W, y);
                    } else {
                        gc.drawImage(shimmer.frame(reducedMotion), x, y);
                    }
                }
            }
            gc.setGlobalAlpha(1);
            for (int i = 0; i < b.actors.size(); i++) {
                var actor = b.actors.get(i);
                int depth = actor.x() + actor.y();
                double cx = centerX(actor.x(), actor.y());
                double foot = depth * HALF_H + WALL_HEIGHT + HALF_H + 6;
                var step = actor.step();
                if (step != null && visible(step.x(), step.y())) {
                    double remaining = step.remaining(seconds, reducedMotion);
                    int sourceDepth = step.x() + step.y();
                    if (d != (remaining > 0.5 ? sourceDepth : depth)) continue;
                    cx += Math.round((centerX(step.x(), step.y()) - cx) * remaining);
                    foot += Math.round((sourceDepth - depth) * HALF_H * remaining);
                }
                Image image = art.get(actor.frame());
                double scale = 30 / Math.max(image.getWidth(), image.getHeight());
                double w = image.getWidth() * scale, h = image.getHeight() * scale;
                gc.drawImage(image, cx - w / 2, foot - h, w, h);
                SpriteRenderer.drawHit(gc, actor, seconds, reducedMotion, cx, foot - h / 2, art.get(GameArt.HIT));
            }
            gc.setStroke(WARNING);
            gc.setLineWidth(2);
            for (int i = 0; i < b.targets.size(); i++) {
                var t = b.targets.get(i);
                int cx = centerX(t.x(), t.y());
                outline(gc, cx, cy);
                gc.strokeLine(cx - 5, cy + 8, cx + 5, cy + 3);
            }
        }
        gc.restore();
    }

    private static void outline(GraphicsContext gc, int cx, int cy) {
        gc.beginPath();
        gc.moveTo(cx, cy - HALF_H + 2);
        gc.lineTo(cx + HALF_W - 3, cy);
        gc.lineTo(cx, cy + HALF_H - 2);
        gc.lineTo(cx - HALF_W + 3, cy);
        gc.closePath();
        gc.stroke();
    }
}

