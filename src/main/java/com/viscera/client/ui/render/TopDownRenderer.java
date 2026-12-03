package com.viscera.client.ui.render;

import com.viscera.client.ui.Theme;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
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
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;

/** Draws a player's visible terrain at 32 logical pixels per tile, shown {@link #ZOOM} times larger.
 * Construct on the JavaFX thread. */
public final class TopDownRenderer implements CanvasRenderer {
    /** Side of a square map tile in logical pixels. */
    public static final int TILE_SIZE = 32;
    /** Screen pixels per logical pixel: a tile is shown 64 pixels wide. Cached layers are baked at
     * this density so the team's detailed art stays sharp instead of being blown up. */
    public static final int ZOOM = 2;
    private static final Color VOID = Color.web(Theme.VOID);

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
    private final List<Cell> exits = new ArrayList<>();
    private final List<Cell> cells;
    private final String theme;
    private final int columns;
    private final int rows;
    private Image highContrastBase;
    private boolean highContrast;
    private final Cell[][] grid;
    private int[] frontier;
    private Image oldBase;
    private double changeStart = Double.NEGATIVE_INFINITY;
    private double doorOpenStart = Double.NEGATIVE_INFINITY;
    private int[] changed = new int[0];
    private int[] lies = new int[0];
    private int focusX = -1;
    private int focusY = -1;
    private RadialGradient light;

    /**
     * Builds the terrain layer once for this visible floor revision.
     * @param width columns
     * @param height rows
     * @param cells visible cells with distinct, in-bounds positions
     */
    public TopDownRenderer(int width, int height, List<Cell> cells) {
        this(width, height, cells, "hospital");
    }

    public TopDownRenderer(int width, int height, List<Cell> cells, String theme) {
        if (width < 1 || height < 1) {
            throw new IllegalArgumentException("Floor dimensions must be positive");
        }
        String safeTheme = (theme == null || theme.isBlank()) ? "hospital" : theme;
        this.theme = safeTheme;
        this.cells = List.copyOf(cells);
        this.columns = width;
        this.rows = height;
        // the layer is put together from pre-baked tile pixels: no drawing or GPU read-back per move
        int px = TILE_SIZE * ZOOM;
        WritableImage layer = new WritableImage(Math.multiplyExact(width, px), Math.multiplyExact(height, px));
        PixelWriter out = layer.getPixelWriter();
        occupied = new boolean[height][width];
        grid = new Cell[height][width];
        for (Cell cell : cells) {
            int x = cell.x(), y = cell.y();
            if (x < 0 || x >= width || y < 0 || y >= height || occupied[y][x]) {
                throw new IllegalArgumentException("Invalid or duplicate cell at " + x + ", " + y);
            }
            occupied[y][x] = true;
            grid[y][x] = cell;
            if (cell.believed()) {
                beliefs.add(cell);
            }
            if (cell.terrain() == Terrain.EXIT) {
                exits.add(cell);
            }
        }
        for (Cell cell : cells) {
            int x = cell.x(), y = cell.y();
            out.setPixels(x * px, y * px, px, px, FORMAT, look(safeTheme, grid, cell.terrain(), cell.believed(), x, y), 0, px);
        }
        int[] unknown = voidTile();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (!occupied[y][x]) {
                    out.setPixels(x * px, y * px, px, px, FORMAT, unknown, 0, px);
                }
            }
        }
        base = layer;
        frontier = BeliefChanges.frontier(grid);
    }

    private static final WritablePixelFormat<IntBuffer> FORMAT = PixelFormat.getIntArgbPreInstance();
    /** Remembered tiles come in a few grain patterns, picked by position so the grain never crawls. */
    private static final int GRAIN_VARIANTS = 8;
    /** Each tile's finished look as pixels, baked once per theme+variant: index 0 is sight, then memory variants. */
    private static final java.util.Map<String, int[][]> LOOKS = new java.util.HashMap<>();
    private static int[] voidPixels;

    private static int[] voidTile() {
        if (voidPixels == null) {
            voidPixels = new int[TILE_SIZE * ZOOM * TILE_SIZE * ZOOM];
            java.util.Arrays.fill(voidPixels, argbPre(VOID));
        }
        return voidPixels;
    }

    private static int argbPre(Color c) {
        int a = (int) Math.round(c.getOpacity() * 255);
        return a << 24 | (int) Math.round(c.getRed() * a) << 16 | (int) Math.round(c.getGreen() * a) << 8
                | (int) Math.round(c.getBlue() * a);
    }

    private static boolean isWall(Cell[][] grid, int x, int y) {
        if (y < 0 || y >= grid.length || x < 0 || x >= grid[0].length) {
            return false;
        }
        Cell cell = grid[y][x];
        return cell != null && cell.terrain() == Terrain.WALL;
    }

    /** Returns the rotation in degrees (0, 90, 180, 270) if this wall sits at a turn corner, or -1 for a pillar. */
    static int wallCornerAngle(Cell[][] grid, int x, int y) {
        boolean n = isWall(grid, x, y - 1);
        boolean s = isWall(grid, x, y + 1);
        boolean w = isWall(grid, x - 1, y);
        boolean e = isWall(grid, x + 1, y);

        if (n && e && !s && !w) return 0;
        if (s && e && !n && !w) return 90;
        if (s && w && !n && !e) return 180;
        if (n && w && !s && !e) return 270;

        if (n && s && w && e) {
            if (!isWall(grid, x - 1, y + 1)) return 0;
            if (!isWall(grid, x - 1, y - 1)) return 90;
            if (!isWall(grid, x + 1, y - 1)) return 180;
            if (!isWall(grid, x + 1, y + 1)) return 270;
        }
        return -1;
    }

    /**
     * Deterministically replaces ~42% of existing walls with unrotated corners:
     * 58% wall (0), 14% corner_01 (1), 14% corner_02 (2), 14% corner_03 (3).
     */
    static int wallSpriteVariant(int x, int y) {
        int h = x * 0x27d4eb2d ^ y * 0x165667b1;
        h ^= (h >>> 15);
        int bucket = Math.floorMod(h, 100);
        if (bucket < 58) return 0;
        if (bucket < 72) return 1;
        if (bucket < 86) return 2;
        return 3;
    }

    /** Returns frame 1..4 for the 1.8s exit door complete animation. */
    static int doorFrameIndex(double elapsedSeconds) {
        if (elapsedSeconds < 0) return 1;
        if (elapsedSeconds >= 1.8) return 4;
        return Math.min(4, 1 + (int) (elapsedSeconds / 0.45));
    }

    private static int[] look(String theme, Cell[][] grid, Terrain terrain, boolean memory, int x, int y) {
        int wallVariant = (terrain == Terrain.WALL) ? wallSpriteVariant(x, y) : -1;
        int tileVariant;
        if (terrain == Terrain.FLOOR || terrain == Terrain.CAUTION || terrain == Terrain.DEEP_WATER
                || terrain == Terrain.SPIKES || terrain == Terrain.POISON_VENT) {
            tileVariant = 1 + Math.floorMod(x * 11 + y * 17, 8);
        } else {
            tileVariant = 1;
        }
        String key = theme + ":" + terrain.name() + ":" + tileVariant + ":" + wallVariant;
        int[][] looks = LOOKS.computeIfAbsent(key, k -> new int[1 + GRAIN_VARIANTS][]);
        int i = memory ? 1 + Math.floorMod(x * 7 + y * 13, GRAIN_VARIANTS) : 0;
        if (looks[i] == null) {
            int px = TILE_SIZE * ZOOM;
            Canvas tile = new Canvas(px, px);
            GraphicsContext gc = tile.getGraphicsContext2D();
            gc.scale(ZOOM, ZOOM);
            gc.setImageSmoothing(true); // the pack's tiles are larger than a tile on screen
            gc.setFill(VOID);
            gc.fillRect(0, 0, TILE_SIZE, TILE_SIZE);
            gc.save();
            if (memory) {
                // the host's memory: faded, cool and grainy; the same for every believed tile
                gc.setEffect(MemoryLook.adjust(terrain == Terrain.WALL));
            }
            Image floorImg = GameArt.loadThemed(theme, "environment/tiles/{theme}/tile_0" + tileVariant);
            if (terrain == Terrain.CAUTION) {
                gc.drawImage(floorImg, 0, 0, TILE_SIZE, TILE_SIZE);
                gc.setEffect(null); // the caution marker stays readable
                gc.drawImage(GameArt.CAUTION.load(), 5, 5, TILE_SIZE - 10, TILE_SIZE - 10);
            } else if (terrain == Terrain.DEEP_WATER) {
                gc.drawImage(floorImg, 0, 0, TILE_SIZE, TILE_SIZE);
                gc.drawImage(GameArt.loadThemed(theme, "environment/hazards/water/{theme}/water_hazard_01"),
                        0, 0, TILE_SIZE, TILE_SIZE);
            } else if (terrain == Terrain.FLOOR) {
                gc.drawImage(floorImg, 0, 0, TILE_SIZE, TILE_SIZE);
            } else if (terrain == Terrain.WALL) {
                if (wallVariant > 0) {
                    gc.drawImage(GameArt.loadThemed(theme, "environment/tiles/{theme}/doors/corner_0" + wallVariant),
                            0, 0, TILE_SIZE, TILE_SIZE);
                } else {
                    gc.drawImage(GameArt.loadThemed(theme, "environment/tiles/{theme}/doors/pillar_01"),
                            0, 0, TILE_SIZE, TILE_SIZE);
                }
            } else if (terrain == Terrain.EXIT) {
                gc.drawImage(GameArt.loadThemed(theme, "environment/tiles/{theme}/doors/door_01"),
                        0, 0, TILE_SIZE, TILE_SIZE);
            } else {
                gc.drawImage(floorImg, 0, 0, TILE_SIZE, TILE_SIZE);
                gc.drawImage(terrain.art.load(), 0, 0, TILE_SIZE, TILE_SIZE);
            }
            gc.restore();
            if (memory) {
                MemoryLook.grain(gc, 0, 0, TILE_SIZE, i, i * 31);
            }
            int[] pixels = new int[px * px];
            tile.snapshot(null, null).getPixelReader().getPixels(0, 0, px, px, FORMAT, pixels, 0, px);
            looks[i] = pixels;
        }
        return looks[i];
    }

    /**
     * Carries on from the renderer this one replaces: tiles whose look changed
     * cross-fade from the old look (memory developing into sight, or sight fading
     * back into memory), and a tile that turned out to be a lie cracks open.
     * Under reduced motion tiles change at once and the lie is only outlined.
     *
     * @param previous      the renderer being replaced, may be null
     * @param seconds       the current animation time
     * @param lieCaught     whether this change caught a lie
     * @param reducedMotion no animation
     */
    @Override
    public void continueFrom(CanvasRenderer previous, double seconds, boolean lieCaught, boolean reducedMotion) {
        if (!(previous instanceof TopDownRenderer old) || old.columns != columns || old.rows != rows) {
            return;
        }
        oldBase = old.base;
        changeStart = seconds;
        changed = reducedMotion ? new int[0] : BeliefChanges.changed(old.grid, cells);
        lies = BeliefChanges.lies(old.grid, cells, lieCaught);
        this.doorOpenStart = old.doorOpenStart;
    }

    /** Centres the soft light on the parasite's tile.
     * @param x column
     * @param y row
     */
    @Override
    public void setFocus(int x, int y) {
        if (x == focusX && y == focusY) {
            return;
        }
        focusX = x;
        focusY = y;
        double cx = (x + 0.5) * TILE_SIZE, cy = (y + 0.5) * TILE_SIZE;
        light = new RadialGradient(0, 0, cx, cy, MemoryLook.LIGHT_TILES * TILE_SIZE, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(255, 230, 170, 0.08)), new Stop(0.3, Color.TRANSPARENT),
                new Stop(1, Color.rgb(5, 3, 10, MemoryLook.LIGHT_EDGE_ALPHA)));
    }

    @Override
    public void startDoorOpenAnimation(double startSeconds) {
        this.doorOpenStart = startSeconds;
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
        Canvas layer = new Canvas((double) columns * TILE_SIZE * ZOOM, (double) rows * TILE_SIZE * ZOOM);
        GraphicsContext gc = layer.getGraphicsContext2D();
        gc.scale(ZOOM, ZOOM);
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

    @Override
    public void setFlourishes(List<SpriteRenderer.Flourish> flourishes) {
        sprites.setFlourishes(flourishes);
    }

    @Override
    public void setEffects(List<EffectLayer.Burst> bursts, List<EffectLayer.Popup> popups) {
        sprites.setEffects(bursts, popups);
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
        // the screen may be drawing zoomed in: work out the visible area in map pixels
        double zoom = gc.getTransform().getMxx();
        double width = gc.getCanvas().getWidth() / zoom, height = gc.getCanvas().getHeight() / zoom;
        double visibleWidth = Math.min(width, terrain.getWidth() / ZOOM - x);
        double visibleHeight = Math.min(height, terrain.getHeight() / ZOOM - y);
        if (visibleWidth < width || visibleHeight < height) {
            gc.setFill(highContrast ? Color.BLACK : VOID);
            gc.fillRect(0, 0, width, height);
        }
        gc.translate(-x, -y);
        if (visibleWidth > 0 && visibleHeight > 0) {
            gc.drawImage(terrain, x * ZOOM, y * ZOOM, visibleWidth * ZOOM, visibleHeight * ZOOM,
                    x, y, visibleWidth, visibleHeight);
        }
        if (!highContrast && Double.isFinite(doorOpenStart)) {
            int frame = doorFrameIndex(seconds - doorOpenStart);
            Image doorImg = GameArt.loadThemed(theme, "environment/tiles/{theme}/doors/door_0" + frame);
            for (Cell exit : exits) {
                gc.drawImage(doorImg, exit.x() * TILE_SIZE, exit.y() * TILE_SIZE, TILE_SIZE, TILE_SIZE);
            }
        }
        double right = x + width, bottom = y + height;
        if (highContrast) {
            // high contrast: every believed tile gets white dashes
            gc.save();
            gc.setStroke(HC_WHITE);
            gc.setLineWidth(2);
            gc.setLineDashes(4, 3);
            for (int i = 0; i < beliefs.size(); i++) {
                Cell cell = beliefs.get(i);
                int left = cell.x() * TILE_SIZE, top = cell.y() * TILE_SIZE;
                if (left >= right || top >= bottom || left + TILE_SIZE <= x || top + TILE_SIZE <= y) continue;
                gc.strokeRect(left + 2, top + 2, TILE_SIZE - 4, TILE_SIZE - 4);
            }
            gc.restore();
        } else {
            drawChanges(gc, seconds);
            drawBelievedShimmer(gc, seconds, reducedMotion, x, y, right, bottom);
            drawFrontier(gc, seconds, reducedMotion, x, y, right, bottom);
            if (light != null) {
                gc.setFill(light);
                gc.fillRect(x, y, width, height);
            }
        }
        sprites.draw(gc, occupied, seconds, reducedMotion);
        // above the sprites: the lie is usually the tile the host just stepped onto
        drawLies(gc, seconds, reducedMotion);
        gc.restore();
    }

    /** Cross-fades the tiles whose look just changed from their old look. */
    private void drawChanges(GraphicsContext gc, double seconds) {
        double age = seconds - changeStart;
        if (changed.length == 0 || oldBase == null || age >= MemoryLook.FADE_SECONDS) {
            return;
        }
        double fade = 1 - Math.max(0, age) / MemoryLook.FADE_SECONDS;
        gc.save();
        for (int i = 0; i < changed.length; i += 3) {
            double left = changed[i] * TILE_SIZE, top = changed[i + 1] * TILE_SIZE;
            gc.setGlobalAlpha(fade);
            gc.drawImage(oldBase, left * ZOOM, top * ZOOM, TILE_SIZE * ZOOM, TILE_SIZE * ZOOM,
                    left, top, TILE_SIZE, TILE_SIZE);
            if (changed[i + 2] == 1) {
                // memory developing into sight: a brief warm light
                gc.setGlobalAlpha(0.3 * fade);
                gc.setFill(MemoryLook.WARM);
                gc.fillRect(left, top, TILE_SIZE, TILE_SIZE);
            }
        }
        gc.restore();
    }

    private void drawBelievedShimmer(GraphicsContext gc, double seconds, boolean reducedMotion,
                                     double x, double y, double right, double bottom) {
        gc.save();
        gc.setStroke(Color.web(Theme.SHIMMER));
        gc.setLineWidth(1.25);
        for (int i = 0; i < beliefs.size(); i++) {
            Cell cell = beliefs.get(i);
            int left = cell.x() * TILE_SIZE, top = cell.y() * TILE_SIZE;
            if (left >= right || top >= bottom || left + TILE_SIZE <= x || top + TILE_SIZE <= y) {
                continue;
            }
            gc.setGlobalAlpha(ShimmerEffectRenderer.alpha(seconds, cell.x() + cell.y(), reducedMotion) * 0.65);
            gc.strokeRect(left + 1.5, top + 1.5, TILE_SIZE - 3, TILE_SIZE - 3);
        }
        gc.restore();
    }

    /** The shimmer lives only on the edge of what is known: believed tiles touching verified ground. */
    private void drawFrontier(GraphicsContext gc, double seconds, boolean reducedMotion,
                              double x, double y, double right, double bottom) {
        double alpha = MemoryLook.edgeAlpha(seconds, reducedMotion);
        gc.save();
        gc.setStroke(MemoryLook.EDGE);
        gc.setFill(MemoryLook.EDGE);
        gc.setLineWidth(2);
        if (reducedMotion) {
            gc.setLineDashes(4, 3);
        }
        for (int i = 0; i < frontier.length; i += 3) {
            double left = frontier[i] * TILE_SIZE, top = frontier[i + 1] * TILE_SIZE;
            if (left >= right || top >= bottom || left + TILE_SIZE <= x || top + TILE_SIZE <= y) continue;
            int sides = frontier[i + 2];
            gc.setGlobalAlpha(0.12 * alpha);
            gc.fillRect(left, top, TILE_SIZE, TILE_SIZE);
            gc.setGlobalAlpha(alpha);
            if ((sides & 1) != 0) gc.strokeLine(left + TILE_SIZE - 1, top + 3, left + TILE_SIZE - 1, top + TILE_SIZE - 3);
            if ((sides & 2) != 0) gc.strokeLine(left + 1, top + 3, left + 1, top + TILE_SIZE - 3);
            if ((sides & 4) != 0) gc.strokeLine(left + 3, top + TILE_SIZE - 1, left + TILE_SIZE - 3, top + TILE_SIZE - 1);
            if ((sides & 8) != 0) gc.strokeLine(left + 3, top + 1, left + TILE_SIZE - 3, top + 1);
        }
        gc.restore();
    }

    private void drawLies(GraphicsContext gc, double seconds, boolean reducedMotion) {
        double age = seconds - changeStart;
        for (int i = 0; i < lies.length; i += 2) {
            MemoryLook.crack(gc, oldBase, lies[i] * TILE_SIZE, lies[i + 1] * TILE_SIZE, TILE_SIZE, age, reducedMotion);
        }
    }

    /** Whether a cell is drawn as the host's memory (for tests and the accessibility text).
     * @param x column
     * @param y row
     * @return true for a believed tile, false for verified or unknown
     */
    public boolean isMemory(int x, int y) {
        return x >= 0 && y >= 0 && x < columns && y < rows && grid[y][x] != null && grid[y][x].believed();
    }

    /** Number of believed tiles on the edge of what is known.
     * @return count of frontier tiles
     */
    public int frontierSize() {
        return frontier.length / 3;
    }

    /** Number of tiles currently drawn as a caught lie.
     * @return count of cracked tiles
     */
    public int lieCount() {
        return lies.length / 2;
    }
}
