package com.viscera.client.ui.render;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.stage.Stage;

/** Measures JavaFX frame intervals while displaying the largest procedural floor. */
public final class FloorBenchmark {
    private static final int COLS = 52, ROWS = 36, WIDTH = 1280, HEIGHT = 720;
    private static final int ZOOM = TopDownRenderer.ZOOM;
    private static final int SAMPLES = 360;
    private static final long WARMUP_NS = 3_000_000_000L;
    private static final double TURN_SECONDS = 0.5;
    private static boolean bothPassed;

    private FloorBenchmark() { }

    /** Runs both projections and exits with a failure status if either misses the frame budget.
     * @param args JavaFX arguments
     */
    public static void main(String[] args) {
        Application.launch(Window.class, args);
        if (!bothPassed) System.exit(1);
    }

    /** Runs the same deterministic scene through both renderers in a visible window. */
    public static final class Window extends Application {
        /** Creates the benchmark window. */
        public Window() { }

        /** Starts sampling after the window is shown and the renderer has warmed up. */
        @Override
        public void start(Stage stage) {
            var cells = new ArrayList<TopDownRenderer.Cell>(COLS * ROWS);
            for (int y = 0; y < ROWS; y++) {
                for (int x = 0; x < COLS; x++) {
                    boolean wall = x == 0 || y == 0 || x == COLS - 1 || y == ROWS - 1;
                    var terrain = wall ? TopDownRenderer.Terrain.WALL : TopDownRenderer.Terrain.FLOOR;
                    cells.add(new TopDownRenderer.Cell(x, y, terrain, (x + 2 * y) % 3 == 0));
                }
            }
            var actors = actorsForTurn(0);
            long built = System.nanoTime();
            var top = new TopDownRenderer(COLS, ROWS, cells);
            long topBuild = System.nanoTime() - built;
            built = System.nanoTime();
            var iso = new IsometricRenderer(COLS, ROWS, cells);
            long isoBuild = System.nanoTime() - built;
            System.out.printf("First layer build (loads the art): top-down %.1f ms, isometric %.1f ms%n",
                    topBuild / 1e6, isoBuild / 1e6);
            // the game rebuilds the layer whenever terrain changes, so the warm rebuild is what a move costs
            for (int round = 0; round < 3; round++) {
                built = System.nanoTime();
                new TopDownRenderer(COLS, ROWS, cells);
                topBuild = System.nanoTime() - built;
                built = System.nanoTime();
                new IsometricRenderer(COLS, ROWS, cells);
                isoBuild = System.nanoTime() - built;
            }
            System.out.printf("Rebuild after a move: top-down %.1f ms, isometric %.1f ms%n", topBuild / 1e6, isoBuild / 1e6);
            top.setActors(actors);
            iso.setActors(actors);
            var canvas = new Canvas(WIDTH, HEIGHT);
            stage.setScene(new Scene(new Group(canvas)));
            stage.setTitle("Viscera | 52 x 36 renderer benchmark");
            stage.setResizable(false);
            stage.show();
            System.out.printf("52 x 36 floor, %d believed cells, %d actors, %d targets, %d x %d viewport%n",
                    cells.stream().filter(TopDownRenderer.Cell::believed).count(), actors.size(), actors.size() / 2, WIDTH, HEIGHT);
            new AnimationTimer() {
                final long[] intervals = new long[SAMPLES];
                boolean isometric;
                boolean topPassed;
                int count;
                int previousTurn = -1;
                long start, previous;
                // like the game: the map is drawn ZOOM times larger, so the camera sees a smaller part of it
                final double viewW = (double) WIDTH / ZOOM, viewH = (double) HEIGHT / ZOOM;
                final Camera2D topCamera = new Camera2D(COLS * 32, ROWS * 32, viewW, viewH);
                final Camera2D isoCamera = new Camera2D(iso.pixelWidth(), iso.pixelHeight(), viewW, viewH);

                @Override public void handle(long now) {
                    if (start == 0) start = now;
                    double seconds = (now - start) / 1e9;
                    var camera = isometric ? isoCamera : topCamera;
                    double maxX = (isometric ? iso.pixelWidth() : COLS * 32) - viewW;
                    double maxY = (isometric ? iso.pixelHeight() : ROWS * 32) - viewH;
                    camera.panBy(maxX * (0.5 + 0.32 * Math.sin(seconds)) - camera.x(),
                            maxY * (0.5 + 0.32 * Math.cos(seconds)) - camera.y());
                    camera.update(true);
                    CanvasRenderer renderer = isometric ? iso : top;
                    int turn = (int) (seconds / TURN_SECONDS);
                    if (turn != previousTurn) {
                        renderer.setActors(actorsForTurn(turn));
                        // the worst case: every pair has a kill, two numbers and a death playing at once
                        double time = turn * TURN_SECONDS;
                        var bursts = new ArrayList<EffectLayer.Burst>();
                        var popups = new ArrayList<EffectLayer.Popup>();
                        var flourishes = new ArrayList<SpriteRenderer.Flourish>();
                        for (var actor : actorsForTurn(turn)) {
                            if (actor.art() == GameArt.CRAWLER) {
                                bursts.add(new EffectLayer.Burst("damage", actor.x(), actor.y(), time));
                                popups.add(new EffectLayer.Popup(-6, false, actor.x(), actor.y(), time));
                                flourishes.add(new SpriteRenderer.Flourish(GameArt.CRAWLER, "death", actor.x() + 1,
                                        actor.y(), time));
                            } else {
                                popups.add(new EffectLayer.Popup(-3, true, actor.x(), actor.y(), time));
                            }
                        }
                        renderer.setEffects(bursts, popups);
                        renderer.setFlourishes(flourishes);
                        previousTurn = turn;
                    }
                    var gc = canvas.getGraphicsContext2D();
                    gc.save();
                    gc.scale(ZOOM, ZOOM);
                    renderer.render(gc, seconds, false, camera);
                    gc.restore();
                    if (now - start < WARMUP_NS) return;
                    if (previous != 0) intervals[count++] = now - previous;
                    previous = now;
                    if (count < SAMPLES) return;
                    boolean passed = report(isometric ? "Isometric" : "Top-down", intervals);
                    if (isometric) {
                        bothPassed = topPassed && passed;
                        stop();
                        stage.close();
                    } else {
                        topPassed = passed;
                        isometric = true;
                        count = 0;
                        previousTurn = -1;
                        start = previous = 0;
                    }
                }
            }.start();
        }
    }

    // Pairs advance one tile together; the Guard takes a hit and announces its next step on each mock turn.
    private static List<SpriteRenderer.Actor> actorsForTurn(int turn) {
        var actors = new ArrayList<SpriteRenderer.Actor>();
        int offset = turn % 2;
        double time = turn * TURN_SECONDS;
        for (int row = 4; row < ROWS - 1; row += 8) {
            int y = row + offset;
            for (int x = 4; x < COLS - 1; x += 8) {
                actors.add(new SpriteRenderer.Actor(GameArt.GUARD, x, y, List.of(), time,
                        new SpriteRenderer.Step(x, row + 1 - offset, time), false,
                        new SpriteRenderer.Target(x - 1, y)));
                actors.add(new SpriteRenderer.Actor(GameArt.CRAWLER, x + 1, y,
                        List.of(new SpriteRenderer.Target(x, y)), Double.NEGATIVE_INFINITY,
                        new SpriteRenderer.Step(x + 1, row + 1 - offset, time)));
            }
        }
        return actors;
    }

    private static boolean report(String view, long[] intervals) {
        Arrays.sort(intervals);
        long total = Arrays.stream(intervals).sum();
        long late = Arrays.stream(intervals).filter(ns -> ns > 1_000_000_000L / 30).count();
        System.out.printf(Locale.ROOT, "%s: %.1f average FPS, %.2f ms p95, %.2f ms worst, %d/%d over 33.33 ms%n",
                view, 1e9 * intervals.length / total, intervals[(int) Math.ceil(.95 * intervals.length) - 1] / 1e6,
                intervals[intervals.length - 1] / 1e6, late, intervals.length);
        return late == 0;
    }
}
