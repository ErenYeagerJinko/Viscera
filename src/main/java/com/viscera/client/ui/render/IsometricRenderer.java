package com.viscera.client.ui.render;

import com.viscera.client.ui.Theme;
import com.viscera.client.ui.render.TopDownRenderer.Cell;
import com.viscera.client.ui.render.TopDownRenderer.Terrain;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import javafx.geometry.Rectangle2D;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import java.nio.IntBuffer;
import javafx.scene.image.Image;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.image.WritablePixelFormat;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;

/** Draws 64 by 32 diamonds with upright sprites and 24-pixel wall faces. */
public final class IsometricRenderer implements CanvasRenderer {
    private static final int HALF_W = 32, HALF_H = 16, WALL_HEIGHT = 24;
    private static final double SPRITE_HEIGHT = 30;
    private static final int ZOOM = TopDownRenderer.ZOOM;
    /** Tiles per baked piece of a band: 16 tiles is 2048 pixels, inside every GPU's texture limit. */
    private static final int PART_TILES = 16;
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
    private final String theme;
    private boolean highContrast;
    private double doorOpenStart = Double.NEGATIVE_INFINITY;

    // Foreground terrain must cover sprites and overlays on the preceding diagonal.
    private static final class Band {
        final List<Image> parts = new ArrayList<>(); // the band's terrain, in pieces narrow enough for any GPU
        final List<Integer> partLefts = new ArrayList<>();
        int left;
        int width;
        final List<Cell> beliefs = new ArrayList<>(); // believed tiles on the edge of what is known
        final List<Cell> allBeliefs = new ArrayList<>();
        final List<Cell> exits = new ArrayList<>();
        final List<SpriteRenderer.Actor> actors = new ArrayList<>();
        final List<SpriteRenderer.Target> targets = new ArrayList<>();
        final List<SpriteRenderer.Actor> headings = new ArrayList<>(); // actors whose next step lands here
        final List<SpriteRenderer.Flourish> flourishes = new ArrayList<>();
        final List<EffectLayer.Burst> bursts = new ArrayList<>();
    }

    private List<EffectLayer.Popup> popups = List.of();

    private List<SpriteRenderer.Flourish> flourishes = List.of();

    /** Caches visible terrain by depth.
     * @param width floor columns
     * @param height floor rows
     * @param cells distinct visible tiles
     */
    public IsometricRenderer(int width, int height, List<Cell> cells) {
        this(width, height, cells, "hospital");
    }

    public IsometricRenderer(int width, int height, List<Cell> cells, String theme) {
        if (width < 1 || height < 1) {
            throw new IllegalArgumentException("Floor dimensions must be positive");
        }
        String safeTheme = (theme == null || theme.isBlank()) ? "hospital" : theme;
        this.theme = safeTheme;
        this.height = height;
        grid = new Cell[height][width];
        for (Cell c : cells) {
            if (c.x() < 0 || c.y() < 0 || c.x() >= width || c.y() >= height || grid[c.y()][c.x()] != null) {
                throw new IllegalArgumentException("Invalid or duplicate tile: " + c);
            }
            grid[c.y()][c.x()] = c;
        }
        bands = new Band[width + height - 1];
        for (int depth = 0; depth < bands.length; depth++) {
            int first = Math.max(0, depth - height + 1), last = Math.min(width - 1, depth);
            Band band = new Band();
            bands[depth] = band;
            band.left = centerX(first, depth - first) - HALF_W;
            band.width = (last - first + 1) * 2 * HALF_W;
            for (int from = first; from <= last; from += PART_TILES) {
                int to = Math.min(last, from + PART_TILES - 1);
                int partLeft = centerX(from, depth - from) - HALF_W;
                // put together from pre-baked tile pixels (zoomed in, so the art stays sharp);
                // tiles in one band sit side by side and never overlap
                WritableImage strip = new WritableImage((to - from + 1) * LOOK_W, LOOK_H);
                PixelWriter out = strip.getPixelWriter();
                for (int x = from; x <= to; x++) {
                    Cell cell = grid[depth - x][x];
                    if (cell != null) {
                        out.setPixels((centerX(x, depth - x) - partLeft - HALF_W) * ZOOM, 0, LOOK_W, LOOK_H, FORMAT,
                                look(safeTheme, cell.terrain(), cell.believed(), x, depth - x), 0, LOOK_W);
                        if (cell.believed()) {
                            band.allBeliefs.add(cell);
                            if (onEdge(cell)) band.beliefs.add(cell);
                        }
                        if (cell.terrain() == Terrain.EXIT) {
                            band.exits.add(cell);
                        }
                    }
                }
                band.parts.add(strip);
                band.partLefts.add(partLeft);
            }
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

    /** One column and one row on the isometric floor: {colX, colY, rowX, rowY}. */
    private static final double[] ON_DIAMOND = {HALF_W, HALF_H, -HALF_W, HALF_H};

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

    /** One tile's finished look, baked once and reused (the memory effect is too slow to run per tile).
     * Index 0 is sight, 1 is memory. */
    private static final java.util.Map<String, int[][]> LOOKS = new java.util.HashMap<>();
    private static final int LOOK_W = 2 * HALF_W * ZOOM, LOOK_H = (WALL_HEIGHT + 2 * HALF_H) * ZOOM;
    private static final WritablePixelFormat<IntBuffer> FORMAT = PixelFormat.getIntArgbPreInstance();

    private boolean isWallAt(int x, int y) {
        return visible(x, y) && grid[y][x].terrain() == Terrain.WALL;
    }

    private int wallShadowMask(int x, int y) {
        int mask = 0;
        if (isWallAt(x, y - 1)) mask |= 1; // North-East edge in iso
        if (isWallAt(x - 1, y)) mask |= 2; // North-West edge in iso
        if (isWallAt(x, y + 1)) mask |= 4; // South-West edge in iso
        if (isWallAt(x + 1, y)) mask |= 8; // South-East edge in iso
        return mask;
    }

    private int[] look(String theme, Terrain terrain, boolean memory, int x, int y) {
        int wallVariant = (terrain == Terrain.WALL) ? TopDownRenderer.wallSpriteVariant(x, y) : -1;
        int tileVariant;
        if (terrain == Terrain.FLOOR || terrain == Terrain.CAUTION || terrain == Terrain.DEEP_WATER
                || terrain == Terrain.SPIKES || terrain == Terrain.POISON_VENT) {
            tileVariant = 1 + Math.floorMod(x * 11 + y * 17, 8);
        } else {
            tileVariant = 1;
        }
        int shadowMask = (terrain == Terrain.WALL) ? 0 : wallShadowMask(x, y);
        String key = theme + ":" + terrain.name() + ":" + tileVariant + ":" + wallVariant + ":" + shadowMask;
        int[][] looks = LOOKS.computeIfAbsent(key, k -> new int[2][]);
        int i = memory ? 1 : 0;
        if (looks[i] == null) {
            Canvas one = new Canvas(LOOK_W, LOOK_H);
            GraphicsContext gc = one.getGraphicsContext2D();
            gc.scale(ZOOM, ZOOM);
            gc.setImageSmoothing(true);
            tile(gc, theme, terrain, HALF_W, memory, tileVariant, wallVariant, shadowMask);
            SnapshotParameters transparent = new SnapshotParameters();
            transparent.setFill(Color.TRANSPARENT);
            int[] pixels = new int[LOOK_W * LOOK_H];
            one.snapshot(transparent, null).getPixelReader().getPixels(0, 0, LOOK_W, LOOK_H, FORMAT, pixels, 0, LOOK_W);
            looks[i] = pixels;
        }
        return looks[i];
    }

    private void tile(GraphicsContext gc, String theme, Terrain terrain, int cx, boolean memory,
                      int tileVariant, int wallVariant, int shadowMask) {
        gc.save();
        if (memory) {
            // the host's memory: faded and cool, the same for every believed tile
            gc.setEffect(MemoryLook.adjust(terrain == Terrain.WALL));
        }
        tile(gc, theme, terrain, cx, tileVariant, wallVariant, shadowMask);
        gc.restore();
    }

    private void tile(GraphicsContext gc, String theme, Terrain terrain, int cx,
                      int tileVariant, int wallVariant, int shadowMask) {
        boolean wall = terrain == Terrain.WALL;
        if (wall) {
            drawIsoWallFaces(gc, cx);
        }
        gc.save();
        gc.transform(1, 0.5, -1, 0.5, cx, wall ? 0 : WALL_HEIGHT);
        if (wall) {
            if (wallVariant > 0) {
                gc.drawImage(GameArt.loadThemed(theme, "environment/tiles/{theme}/doors/corner_0" + wallVariant),
                        0, 0, 32, 32);
            } else {
                gc.drawImage(GameArt.loadThemed(theme, "environment/tiles/{theme}/doors/pillar_01"), 0, 0, 32, 32);
            }
        } else {
            Image floorImg = GameArt.loadThemed(theme, "environment/tiles/{theme}/tile_0" + tileVariant);
            if (terrain == Terrain.CAUTION) {
                gc.drawImage(floorImg, 0, 0, 32, 32);
            } else if (terrain == Terrain.DEEP_WATER) {
                gc.drawImage(floorImg, 0, 0, 32, 32);
                gc.drawImage(GameArt.loadThemed(theme, "environment/hazards/water/{theme}/water_hazard_01"), 0, 0, 32, 32);
            } else if (terrain == Terrain.FLOOR) {
                gc.drawImage(floorImg, 0, 0, 32, 32);
            } else if (terrain == Terrain.EXIT) {
                gc.drawImage(GameArt.loadThemed(theme, "environment/tiles/{theme}/doors/door_01"), 0, 0, 32, 32);
            } else {
                gc.drawImage(floorImg, 0, 0, 32, 32);
                gc.drawImage(art.computeIfAbsent(terrain.art, GameArt::load), 0, 0, 32, 32);
            }
        }
        gc.restore();
        if (wall) {
            drawIsoWallRim(gc, cx);
        } else if (shadowMask != 0) {
            drawFloorOcclusion(gc, cx, shadowMask);
        }
        if (terrain == Terrain.CAUTION) {
            gc.drawImage(art.computeIfAbsent(GameArt.CAUTION, GameArt::load), cx - 10, WALL_HEIGHT + 6, 20, 20);
        }
    }

    private static void drawIsoWallFaces(GraphicsContext gc, int cx) {
        LinearGradient leftShade = new LinearGradient(0, HALF_H, 0, 2 * HALF_H + WALL_HEIGHT, false, CycleMethod.NO_CYCLE,
                new Stop(0, LEFT.brighter()), new Stop(0.75, LEFT), new Stop(1, LEFT.darker()));
        LinearGradient rightShade = new LinearGradient(0, HALF_H, 0, 2 * HALF_H + WALL_HEIGHT, false, CycleMethod.NO_CYCLE,
                new Stop(0, RIGHT.brighter()), new Stop(0.75, RIGHT), new Stop(1, RIGHT.darker()));
        gc.setFill(leftShade);
        gc.fillPolygon(new double[]{cx, cx - HALF_W, cx - HALF_W, cx},
                new double[]{2 * HALF_H, HALF_H, HALF_H + WALL_HEIGHT, 2 * HALF_H + WALL_HEIGHT}, 4);
        gc.setFill(rightShade);
        gc.fillPolygon(new double[]{cx, cx + HALF_W, cx + HALF_W, cx},
                new double[]{2 * HALF_H, HALF_H, HALF_H + WALL_HEIGHT, 2 * HALF_H + WALL_HEIGHT}, 4);
    }

    private static void drawIsoWallRim(GraphicsContext gc, int cx) {
        gc.save();
        // Crisp 2.5D bevel highlight on the upper edges and a dark contact base
        gc.setStroke(Color.rgb(255, 255, 255, 0.16));
        gc.setLineWidth(1);
        gc.strokeLine(cx - HALF_W, HALF_H, cx, 2 * HALF_H);
        gc.strokeLine(cx, 2 * HALF_H, cx + HALF_W, HALF_H);
        gc.setStroke(Color.rgb(0, 0, 0, 0.35));
        gc.strokeLine(cx, 2 * HALF_H, cx, 2 * HALF_H + WALL_HEIGHT);
        gc.strokeLine(cx - HALF_W, HALF_H + WALL_HEIGHT, cx, 2 * HALF_H + WALL_HEIGHT);
        gc.strokeLine(cx, 2 * HALF_H + WALL_HEIGHT, cx + HALF_W, HALF_H + WALL_HEIGHT);
        gc.restore();
    }

    private static void drawFloorOcclusion(GraphicsContext gc, int cx, int mask) {
        int topY = WALL_HEIGHT;
        gc.save();
        gc.setLineWidth(4);
        if ((mask & 1) != 0) { // North wall casts shadow along top-right edge
            gc.setStroke(Color.rgb(0, 0, 0, 0.32));
            gc.strokeLine(cx, topY + 2, cx + HALF_W - 2, topY + HALF_H);
        }
        if ((mask & 2) != 0) { // West wall casts shadow along top-left edge
            gc.setStroke(Color.rgb(0, 0, 0, 0.38));
            gc.strokeLine(cx - HALF_W + 2, topY + HALF_H, cx, topY + 2);
        }
        gc.setLineWidth(2);
        if ((mask & 4) != 0) { // South wall contact occlusion
            gc.setStroke(Color.rgb(0, 0, 0, 0.2));
            gc.strokeLine(cx - HALF_W + 2, topY + HALF_H, cx, topY + 2 * HALF_H - 1);
        }
        if ((mask & 8) != 0) { // East wall contact occlusion
            gc.setStroke(Color.rgb(0, 0, 0, 0.2));
            gc.strokeLine(cx, topY + 2 * HALF_H - 1, cx + HALF_W - 2, topY + HALF_H);
        }
        gc.restore();
    }

    /** Switches the high-contrast look: walls outlined in white, the exit and hazards in yellow.
     * @param on true for high contrast
     */
    @Override
    public void setHighContrast(boolean on) {
        highContrast = on;
    }

    @Override
    public void startDoorOpenAnimation(double startSeconds) {
        this.doorOpenStart = startSeconds;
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
    public void setEffects(List<EffectLayer.Burst> bursts, List<EffectLayer.Popup> popups) {
        for (Band b : this.bands) {
            b.bursts.clear();
        }
        for (var burst : bursts) {
            if (!visible(burst.x(), burst.y())) continue;
            EffectLayer.preload(burst.effect());
            this.bands[burst.x() + burst.y()].bursts.add(burst);
        }
        List<EffectLayer.Popup> shown = new ArrayList<>();
        for (var popup : popups) {
            if (visible(popup.x(), popup.y())) shown.add(popup);
        }
        this.popups = shown;
    }

    @Override
    public void setFlourishes(List<SpriteRenderer.Flourish> playing) {
        for (Band b : bands) {
            b.flourishes.clear();
        }
        flourishes = List.copyOf(playing);
        for (var f : flourishes) {
            if (!visible(f.x(), f.y())) continue;
            CharacterFrames.strip(f.art(), f.strip());
            CharacterFrames.anchor(f.art());
            bands[f.x() + f.y()].flourishes.add(f);
        }
    }

    @Override
    public void setActors(List<SpriteRenderer.Actor> actors) {
        for (Band b : bands) {
            b.actors.clear();
            b.targets.clear();
            b.headings.clear();
        }
        for (var actor : actors) {
            if (!visible(actor.x(), actor.y())) continue;
            CharacterFrames.preload(actor.art());
            if (Double.isFinite(actor.hitAtSeconds())) art.computeIfAbsent(GameArt.HIT, GameArt::load);
            bands[actor.x() + actor.y()].actors.add(actor);
            var step = actor.step();
            if (step != null && visible(step.x(), step.y())) bands[step.x() + step.y()].actors.add(actor);
            for (var target : actor.targets()) {
                if (visible(target.x(), target.y())) bands[target.x() + target.y()].targets.add(target);
            }
            var next = actor.next();
            if (next != null && visible(next.x(), next.y())) bands[next.x() + next.y()].headings.add(actor);
        }
    }

    @Override
    public void render(GraphicsContext gc, double seconds, boolean reducedMotion, Camera2D camera) {
        gc.save();
        gc.setFill(highContrast ? Color.BLACK : VOID);
        gc.fillRect(0, 0, gc.getCanvas().getWidth(), gc.getCanvas().getHeight());
        // the screen may be drawing zoomed in: work out the visible area in map pixels
        double zoom = gc.getTransform().getMxx();
        double viewWidth = gc.getCanvas().getWidth() / zoom, viewHeight = gc.getCanvas().getHeight() / zoom;
        gc.translate(-Math.round(camera.x()), -Math.round(camera.y()));
        gc.setImageSmoothing(false);
        for (int d = 0; d < bands.length; d++) {
            int top = d * HALF_H;
            if (top + WALL_HEIGHT + 2 * HALF_H < camera.y() || top > camera.y() + viewHeight) continue;
            Band b = bands[d];
            double left = Math.max(b.left, Math.round(camera.x()));
            double right = Math.min(b.left + b.width, Math.round(camera.x()) + viewWidth);
            if (right <= left) continue;
            for (int p = 0; p < b.parts.size(); p++) {
                Image part = b.parts.get(p);
                double partLeft = b.partLefts.get(p);
                double from = Math.max(partLeft, left), to = Math.min(partLeft + part.getWidth() / ZOOM, right);
                if (to > from) {
                    gc.drawImage(part, (from - partLeft) * ZOOM, 0, (to - from) * ZOOM, part.getHeight(),
                            from, top, to - from, part.getHeight() / ZOOM);
                }
            }
            if (!highContrast && Double.isFinite(doorOpenStart) && !b.exits.isEmpty()) {
                int frame = TopDownRenderer.doorFrameIndex(seconds - doorOpenStart);
                Image doorImg = GameArt.loadThemed(theme, "environment/tiles/{theme}/doors/door_0" + frame);
                for (Cell exit : b.exits) {
                    int cx = centerX(exit.x(), exit.y());
                    gc.save();
                    gc.transform(1, 0.5, -1, 0.5, cx, top + WALL_HEIGHT);
                    gc.drawImage(doorImg, 0, 0, 32, 32);
                    gc.restore();
                }
            }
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
                if (SpriteRenderer.covered(flourishes, actor, seconds, reducedMotion)) continue;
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
                Image image = CharacterFrames.frame(actor, seconds, reducedMotion);
                Rectangle2D anchor = CharacterFrames.anchor(actor.art());
                double scale = SPRITE_HEIGHT / Math.max(anchor.getWidth(), anchor.getHeight());
                double h = anchor.getHeight() * scale;
                // stand the idle silhouette on the tile; every frame shares that anchor
                gc.setFill(Color.rgb(0, 0, 0, 0.35));
                gc.fillOval(cx - HALF_W * 0.34, foot - 7, HALF_W * 0.68, 9);
                gc.setImageSmoothing(true);
                if (actor.vacant()) {
                    SpriteRenderer.drawVacancy(gc, cx, foot - 4, HALF_W * 0.6, seconds, reducedMotion);
                    gc.setGlobalAlpha(SpriteRenderer.VACANT_ALPHA); // an empty body: present, but nobody home
                }
                gc.drawImage(image, cx - (anchor.getMinX() + anchor.getWidth() / 2) * scale,
                        foot - (anchor.getMinY() + anchor.getHeight()) * scale,
                        image.getWidth() * scale, image.getHeight() * scale);
                gc.setGlobalAlpha(1);
                gc.setImageSmoothing(false);
                SpriteRenderer.drawHit(gc, actor, seconds, reducedMotion, cx, foot - h / 2, art.get(GameArt.HIT));
            }
            for (int i = 0; i < b.flourishes.size(); i++) {
                var f = b.flourishes.get(i);
                double opacity = f.opacity(seconds, reducedMotion);
                if (opacity <= 0) continue;
                Image image = f.frame(seconds);
                Rectangle2D anchor = CharacterFrames.anchor(f.art());
                double scale = SPRITE_HEIGHT / Math.max(anchor.getWidth(), anchor.getHeight());
                double fx = centerX(f.x(), f.y());
                double foot = d * HALF_H + WALL_HEIGHT + HALF_H + 6;
                gc.setImageSmoothing(true);
                gc.setGlobalAlpha(opacity);
                gc.drawImage(image, fx - (anchor.getMinX() + anchor.getWidth() / 2) * scale,
                        foot - (anchor.getMinY() + anchor.getHeight()) * scale,
                        image.getWidth() * scale, image.getHeight() * scale);
                gc.setGlobalAlpha(1);
                gc.setImageSmoothing(false);
            }
            gc.setStroke(WARNING);
            gc.setLineWidth(2);
            for (int i = 0; i < b.targets.size(); i++) {
                var t = b.targets.get(i);
                int cx = centerX(t.x(), t.y());
                outline(gc, cx, cy);
                gc.strokeLine(cx - 5, cy + 8, cx + 5, cy + 3);
            }
            for (int i = 0; i < b.headings.size(); i++) {
                var actor = b.headings.get(i);
                // laid on the diamond, so it lies on the floor and points along the tile's edge
                SpriteRenderer.drawHeading(gc, centerX(actor.next().x(), actor.next().y()), cy,
                        actor.next().x() - actor.x(), actor.next().y() - actor.y(), ON_DIAMOND, seconds, reducedMotion);
            }
            for (int i = 0; i < b.bursts.size(); i++) {
                var burst = b.bursts.get(i);
                // centred a little above the floor, where the character's body is
                EffectLayer.drawBurst(gc, burst, centerX(burst.x(), burst.y()), cy - SPRITE_HEIGHT / 2.0, TopDownRenderer.TILE_SIZE,
                        seconds, reducedMotion);
            }
        }
        // numbers float above everything, so no wall in front ever hides them
        for (int i = 0; i < popups.size(); i++) {
            var p = popups.get(i);
            int depth = p.x() + p.y();
            double head = depth * HALF_H + WALL_HEIGHT + HALF_H - SPRITE_HEIGHT + 4;
            EffectLayer.drawPopup(gc, p, centerX(p.x(), p.y()), head, TopDownRenderer.TILE_SIZE, seconds, reducedMotion);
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

