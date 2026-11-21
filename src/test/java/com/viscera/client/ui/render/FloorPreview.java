package com.viscera.client.ui.render;

import com.viscera.client.ui.render.TopDownRenderer.Cell;
import com.viscera.client.ui.render.TopDownRenderer.Terrain;
import java.util.ArrayList;
import java.util.List;
import javafx.animation.AnimationTimer;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.util.Duration;

/** Standalone mocked section for checking tile knowledge at gameplay size. */
public final class FloorPreview {
    private static final String[] MAP = {
        "   #########        ",
        "   #.......#        ",
        " ###..^....#######  ",
        " #.....~....bbb..#  ",
        " #..v..~....b?b..E  ",
        " #.....~....bbb..#  ",
        " ####...##########  ",
        "    #####           "
    };

    private FloorPreview() { }

    /** Launches the floor preview.
     * @param args JavaFX arguments
     */
    public static void main(String[] args) {
        Application.launch(Window.class, args);
    }

    private static List<Cell> cells() {
        List<Cell> cells = new ArrayList<>();
        for (int y = 0; y < MAP.length; y++) {
            for (int x = 0; x < MAP[y].length(); x++) {
                char symbol = MAP[y].charAt(x);
                if (symbol == ' ') {
                    continue;
                }
                Terrain terrain = switch (symbol) {
                    case '#' -> Terrain.WALL;
                    case '.', 'b' -> Terrain.FLOOR;
                    case '^' -> Terrain.SPIKES;
                    case '~' -> Terrain.DEEP_WATER;
                    case 'v' -> Terrain.POISON_VENT;
                    case '?' -> Terrain.CAUTION;
                    case 'E' -> Terrain.EXIT;
                    default -> throw new IllegalArgumentException("Unexpected terrain " + symbol);
                };
                cells.add(new Cell(x, y, terrain, symbol == 'b' || symbol == '?'));
            }
        }
        return cells;
    }

    static TopDownRenderer section() {
        TopDownRenderer floor = new TopDownRenderer(MAP[0].length(), MAP.length, cells());
        populate(floor, Double.NEGATIVE_INFINITY);
        return floor;
    }

    static IsometricRenderer isometricSection() {
        IsometricRenderer floor = new IsometricRenderer(MAP[0].length(), MAP.length, cells());
        populate(floor, Double.NEGATIVE_INFINITY);
        return floor;
    }

    static void populate(CanvasRenderer floor, double hitAtSeconds) {
        populate(floor, hitAtSeconds, 5, null);
    }

    private static void populate(CanvasRenderer floor, double hitAtSeconds, int medicX, SpriteRenderer.Step step) {
        floor.setActors(List.of(
                new SpriteRenderer.Actor(GameArt.GUARD, 9, 3, List.of(), hitAtSeconds),
                new SpriteRenderer.Actor(GameArt.CRAWLER, 10, 3, List.of(new SpriteRenderer.Target(9, 3))),
                new SpriteRenderer.Actor(GameArt.MEDIC, medicX, 5, List.of(), Double.NEGATIVE_INFINITY, step)));
    }

    /** Displays the rendered section and its motion control. */
    public static final class Window extends Application {
        /** Creates the preview window. */
        public Window() { }

        /** Displays the mock section. */
        @Override
        public void start(Stage stage) {
            TopDownRenderer floor = section();
            IsometricRenderer diamonds = isometricSection();
            int tile = TopDownRenderer.TILE_SIZE;
            Canvas map = new Canvas();
            map.setManaged(false);
            Pane viewport = new Pane(map);
            viewport.setPrefSize(15 * tile, 6 * tile);
            VBox.setVgrow(viewport, Priority.ALWAYS);
            Camera2D camera = new Camera2D(MAP[0].length() * tile, MAP.length * tile, 15 * tile, 6 * tile);
            Camera2D isoCamera = new Camera2D(diamonds.pixelWidth(), diamonds.pixelHeight(), 15 * tile, 6 * tile);
            isoCamera.panBy((diamonds.pixelWidth() - 15 * tile) / 2.0, (diamonds.pixelHeight() - 6 * tile) / 2.0);
            isoCamera.update(true);
            CheckBox iso = new CheckBox("Isometric view");
            iso.setTextFill(Color.WHITE);
            CheckBox motion = new CheckBox("Reduced motion");
            motion.setTextFill(Color.WHITE);
            Label title = new Label("Top-down floor");
            title.setStyle("-fx-font-size: 22px; -fx-text-fill: white;");
            Label key = new Label("Dark · unknown      Outlined · believed      Solid · verified      ? · unidentified danger");
            key.setTextFill(Color.web("#E6E1EA"));
            key.setWrapText(true);
            Label controls = new Label("Corner slashes mark the Crawler’s target · Arrow keys to pan");
            controls.setTextFill(Color.WHITE);
            Button hit = new Button("Hit Guard");
            Button stepMedic = new Button("Move Medic");
            VBox root = new VBox(12, title, viewport, key, new javafx.scene.layout.HBox(14, iso, motion, hit, stepMedic), controls);
            root.setStyle("-fx-background-color: #19151e;");
            root.setPadding(new Insets(18));
            Runnable draw = () -> {
                Camera2D active = iso.isSelected() ? isoCamera : camera;
                CanvasRenderer renderer = iso.isSelected() ? diamonds : floor;
                active.update(motion.isSelected());
                renderer.render(map.getGraphicsContext2D(), System.nanoTime() / 1e9, motion.isSelected(), active);
            };
            PauseTransition clearHit = new PauseTransition(Duration.seconds(SpriteRenderer.STATIC_HIT_SECONDS));
            class Encounter {
                int medicX = 5;
                SpriteRenderer.Step step;
                double hitTime = Double.NEGATIVE_INFINITY;

                void refresh() {
                    populate(floor, hitTime, medicX, step);
                    populate(diamonds, hitTime, medicX, step);
                    draw.run();
                }
            }
            Encounter encounter = new Encounter();
            stepMedic.setOnAction(event -> {
                double now = System.nanoTime() / 1e9;
                if (encounter.step != null && encounter.step.remaining(now, motion.isSelected()) > 0) return;
                encounter.step = motion.isSelected() ? null : new SpriteRenderer.Step(encounter.medicX, 5, now);
                encounter.medicX = encounter.medicX == 5 ? 6 : 5;
                encounter.refresh();
            });
            clearHit.setOnFinished(event -> {
                encounter.hitTime = Double.NEGATIVE_INFINITY;
                encounter.refresh();
            });
            hit.setOnAction(event -> {
                encounter.hitTime = System.nanoTime() / 1e9;
                encounter.refresh();
                clearHit.playFromStart();
            });
            iso.selectedProperty().addListener(obs -> {
                title.setText(iso.isSelected() ? "Isometric floor" : "Top-down floor");
                draw.run();
            });
            Runnable resize = () -> {
                map.setWidth(viewport.getWidth());
                map.setHeight(viewport.getHeight());
                camera.resize(map.getWidth(), map.getHeight());
                isoCamera.resize(map.getWidth(), map.getHeight());
                if (motion.isSelected()) {
                    draw.run();
                }
            };
            viewport.widthProperty().addListener(obs -> resize.run());
            viewport.heightProperty().addListener(obs -> resize.run());
            AnimationTimer animation = new AnimationTimer() {
                @Override public void handle(long now) {
                    draw.run();
                }
            };
            motion.selectedProperty().addListener((obs, oldValue, selected) -> {
                if (selected) {
                    animation.stop();
                    encounter.step = null;
                    encounter.refresh();
                } else {
                    animation.start();
                }
            });
            Scene scene = new Scene(root, 540, 370);
            scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
                Camera2D active = iso.isSelected() ? isoCamera : camera;
                switch (event.getCode()) {
                    case LEFT -> active.panBy(-tile, 0);
                    case RIGHT -> active.panBy(tile, 0);
                    case UP -> active.panBy(0, -tile);
                    case DOWN -> active.panBy(0, tile);
                    default -> { return; }
                }
                if (motion.isSelected()) {
                    draw.run();
                }
                event.consume();
            });
            stage.setScene(scene);
            stage.setTitle("Viscera | Floor preview");
            stage.setOnHidden(e -> {
                animation.stop();
                clearHit.stop();
            });
            stage.show();
            animation.start();
        }
    }
}
