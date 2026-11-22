package com.viscera.client.ui.render;

import com.viscera.client.ui.Theme;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.EnumMap;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.stage.Screen;

/** Interactive review of the team's artwork in a locally mocked dungeon. */
public final class AssetPreview {
    private static final int NATIVE_TILE = 32;
    private static final int LARGE_TILE = 40;
    private static final int DETAIL_TILE = 128;
    private static final String CARD = "-fx-background-color: #19151e; -fx-background-radius: 6;";
    private static final String MUTED = "#c5b7c8";
    private static final String CONTROLS = """
            .review-control {
                -fx-background-color: #211d29; -fx-text-fill: #d8d0dd;
                -fx-border-color: #4e424e; -fx-border-radius: 3; -fx-background-radius: 3;
                -fx-padding: 4 11; -fx-cursor: hand;
            }
            .review-control:selected { -fx-background-color: #32413d; -fx-text-fill: #c0f7e8; -fx-border-color: #85b9a7; }
            .review-control:hover { -fx-border-color: #b9adba; }
            .review-control:focused { -fx-border-color: #eed981; -fx-border-width: 2; -fx-padding: 3 10; }
            """;
    private static final String STYLESHEET = "data:text/css;base64,"
            + Base64.getEncoder().encodeToString(CONTROLS.getBytes(StandardCharsets.UTF_8));
    private final EnumMap<GameArt, Image> images = new EnumMap<>(GameArt.class);
    private GameArt selected = GameArt.GUARD;
    private GameArt encounterHost = GameArt.GUARD;
    private GameArt encounterEnemy = GameArt.CRAWLER;
    private int phase = 1;
    private Runnable stopIdle = () -> {};

    AssetPreview() {
        for (GameArt art : GameArt.values()) {
            images.put(art, art.load());
        }
    }

    /**
     * Opens the viewer using the local resource pack.
     *
     * @param args JavaFX launch arguments
     */
    public static void main(String[] args) {
        Application.launch(PreviewWindow.class, args);
    }

    /** Hosts the viewer independently of game startup. */
    public static final class PreviewWindow extends Application {
        /** Creates the review window. */
        public PreviewWindow() {
        }

        /** Opens the viewer or displays instructions for installing the pack. */
        @Override
        public void start(Stage stage) {
            Parent content;
            try {
                AssetPreview preview = new AssetPreview();
                content = preview.content(false);
                stage.setOnHidden(event -> preview.stopIdle.run());
            } catch (IllegalStateException ex) {
                VBox error = new VBox(label(ex.getMessage(), 15, Theme.TEXT));
                error.setPadding(new Insets(20));
                error.setStyle("-fx-background-color: " + Theme.VOID + ";");
                content = error;
            }
            stage.setTitle("Viscera: Hollow Hosts | Artwork review");
            ScrollPane view = new ScrollPane(content);
            view.setFitToWidth(true);
            view.setStyle("-fx-background: " + Theme.VOID + "; -fx-padding: 0;");
            stage.setScene(new Scene(view));
            view.applyCss();
            view.setPrefViewportWidth(Math.min(content.prefWidth(-1), Screen.getPrimary().getVisualBounds().getWidth() - 32));
            view.setPrefViewportHeight(Math.min(content.prefHeight(-1), Screen.getPrimary().getVisualBounds().getHeight() - 64));
            stage.sizeToScene();
            stage.show();
        }
    }

    Parent content(boolean contrast) {
        CheckBox highContrast = choice("High contrast", "contrast", contrast);
        CheckBox nativeSize = choice("32 px tiles", "native-size", false);
        StackPane map = new StackPane();
        map.setMinSize(0, 0);
        map.setPrefSize(16 * LARGE_TILE, 9 * LARGE_TILE);
        map.setStyle("-fx-background-color: #100e14; -fx-background-radius: 6;");
        VBox inspector = new VBox(9);
        inspector.setPrefWidth(216);
        inspector.setPadding(new Insets(14));
        inspector.setStyle(CARD);
        HBox.setHgrow(inspector, Priority.ALWAYS);
        VBox catalog = new VBox();
        PreviewCatalog catalogControls = new PreviewCatalog();
        Label matchup = heading("");
        Label intent = label("", 13, MUTED);
        ToggleGroup phases = new ToggleGroup();
        ToggleButton idle = phaseButton("Idle", "phase-idle", phases);
        ToggleButton windup = phaseButton("Wind-up", "phase-windup", phases);
        ToggleButton impact = phaseButton("Impact", "phase-impact", phases);
        windup.setSelected(true);

        class Review {
            void renderMap() {
                String enemy = PreviewCatalog.displayName(encounterEnemy);
                String host = PreviewCatalog.displayName(encounterHost);
                matchup.setText(host + " vs " + enemy);
                intent.setText(switch (phase) {
                    case 0 -> "Both hold position.";
                    case 1 -> enemy + " targets " + host + ".";
                    default -> enemy + " strikes " + host + ".";
                });
                int tileSize = nativeSize.isSelected() ? NATIVE_TILE
                        : Math.max(NATIVE_TILE, Math.min(LARGE_TILE, (int) (map.getWidth() / 16)));
                map.getChildren().setAll(PreviewMap.draw(images, selected, encounterHost, encounterEnemy,
                        highContrast.isSelected(), tileSize, phase, this::select));
            }

            void renderInspector() {
                stopIdle.run();
                stopIdle = () -> {};
                inspect(inspector, highContrast.isSelected(), () -> {
                    if (selected == encounterEnemy && phase != 0) {
                        phase = 0;
                        idle.setSelected(true);
                        renderMap();
                    }
                });
            }

            void render() {
                renderMap();
                renderInspector();
                catalog.getChildren().setAll(catalogControls.build(images, selected, highContrast.isSelected(), this::select));
            }

            void showPhase(int index, ToggleButton button) {
                button.setSelected(true);
                phase = index;
                renderMap();
                renderInspector();
            }

            void select(GameArt art) {
                if (selected != art) {
                    selected = art;
                    switch (art) {
                        case PARASITE, GUARD, BAT, MEDIC, SCOUT -> encounterHost = art;
                        case CRAWLER, HUNTER, BOMBER, WARDEN, SENTRY -> encounterEnemy = art;
                        default -> { /* Terrain selection keeps the encounter's actors. */ }
                    }
                    render();
                }
            }
        }
        Review review = new Review();
        idle.setOnAction(e -> review.showPhase(0, idle));
        windup.setOnAction(e -> review.showPhase(1, windup));
        impact.setOnAction(e -> review.showPhase(2, impact));
        highContrast.selectedProperty().addListener((obs, before, after) -> review.render());
        nativeSize.selectedProperty().addListener((obs, before, after) -> review.renderMap());
        map.widthProperty().addListener(obs -> review.renderMap());
        review.render();

        HBox toolbar = new HBox(16, matchup, spacer(), nativeSize, highContrast);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        HBox playback = new HBox(6, label("Attack study", 13, Theme.TEXT), idle, windup, impact, spacer(), intent);
        playback.setAlignment(Pos.CENTER_LEFT);
        playback.setPadding(new Insets(8, 12, 8, 12));
        playback.setStyle("-fx-background-color: #201c25; -fx-background-radius: 0 0 5 5;");
        VBox tactical = new VBox(map, playback);
        HBox sceneRow = new HBox(14, tactical, inspector);
        VBox body = new VBox(9, toolbar, sceneRow, heading("Sprite collection"), catalog);
        body.setPadding(new Insets(14, 20, 20, 20));
        VBox root = new VBox(banner(), body);
        root.getStylesheets().add(STYLESHEET);
        root.setStyle("-fx-background-color: " + Theme.VOID + "; -fx-font-family: 'Segoe UI';");
        return root;
    }

    private static Region spacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    private static StackPane banner() {
        URL brand = AssetPreview.class.getResource("/hud-and-ui/hud-and-ui_game-logo.png");
        URL cave = AssetPreview.class.getResource("/backgrounds/main_menu_tree_purple.png");
        HBox foreground = new HBox(18);
        foreground.setPadding(new Insets(6, 20, 6, 20));
        foreground.setAlignment(Pos.CENTER_LEFT);
        foreground.setStyle("-fx-background-color: linear-gradient(to right, #100c16 4%, #100c16e8 27%, #130f1d25 65%, #100c16b8);");
        if (brand != null) {
            ImageView logo = new ImageView(new Image(brand.toExternalForm()));
            logo.setAccessibleText("Viscera: Hollow Hosts");
            logo.setFitHeight(84);
            logo.setPreserveRatio(true);
            foreground.getChildren().add(logo);
        } else {
            foreground.getChildren().add(heading("Viscera: Hollow Hosts"));
        }
        foreground.getChildren().addAll(spacer(), label("Artwork review", 16, "#f7eaf0"));
        StackPane hero = new StackPane(foreground);
        hero.setStyle("-fx-background-color: #251f31;" + (cave == null ? "" :
                "-fx-background-image: url('" + cave.toExternalForm() + "');"
                + "-fx-background-size: cover; -fx-background-position: center 42%;"));
        return hero;
    }

    private void inspect(VBox inspector, boolean glyphs, Runnable startIdlePhase) {
        Label name = label(PreviewCatalog.displayName(selected), 24, "#fff2e7");
        name.setId("inspector-name");
        Canvas detailCanvas = sample(DETAIL_TILE, glyphs);
        detailCanvas.setId("detail-frame");
        StackPane closeup = new StackPane(detailCanvas);
        closeup.setMinHeight(148);
        closeup.setStyle("-fx-background-color: radial-gradient(center 50% 50%, radius 80%, #453e4c, #211d28);"
                + "-fx-background-radius: 4;");
        HBox nativeView = new HBox(10, sample(NATIVE_TILE, glyphs), label("32 px in game", 13, MUTED));
        nativeView.setAlignment(Pos.CENTER_LEFT);
        Label detail = label(description(selected), 14, Theme.TEXT);
        detail.setWrapText(true);
        inspector.getChildren().setAll(label("Sprite inspector", 13, Theme.SHIMMER), name, closeup, nativeView, detail);
        if (!glyphs && (selected == encounterHost || selected == encounterEnemy)) {
            ToggleButton play = new ToggleButton("Play idle");
            play.setId("play-idle");
            play.getStyleClass().add("review-control");
            play.setOnAction(e -> {
                if (play.isSelected()) {
                    startIdlePhase.run();
                    nativeView.getChildren().set(0, sample(NATIVE_TILE, false));
                    stopIdle = IdlePreview.play(selected, detailCanvas);
                    play.setText("Pause idle");
                } else {
                    stopIdle.run();
                    play.setText("Play idle");
                }
            });
            inspector.getChildren().add(play);
        }
    }

    private Canvas sample(int size, boolean glyphs) {
        Canvas result = new Canvas(size, size);
        GraphicsContext gc = result.getGraphicsContext2D();
        if (glyphs) {
            MapGlyph.valueOf(selected.name()).draw(gc, 0, 0, size);
        } else {
            Image image = selected == encounterEnemy ? PreviewFrames.enemy(selected, phase, images) : images.get(selected);
            double scale = size / Math.max(image.getWidth(), image.getHeight());
            double width = scale * image.getWidth();
            double height = scale * image.getHeight();
            gc.setImageSmoothing(false);
            gc.drawImage(image, (size - width) / 2, (size - height) / 2, width, height);
        }
        return result;
    }

    private static String description(GameArt art) {
        return switch (art) {
            case PARASITE -> "The parasite possesses a host by moving onto its tile.";
            case GUARD -> "A host with Brace and Shockwave. Its shield marks it in high contrast.";
            case BAT -> "A host with Echo. Look for the winged silhouette at tile size.";
            case MEDIC -> "A host with Mend. The cross identifies it in high contrast.";
            case SCOUT -> "A host with Flare and Piercing Shot. Its glyph is an eye.";
            case CRAWLER -> "A pursuing enemy. The arrow points to the tile it will attack.";
            case SENTRY -> "A stationary enemy with a rotating vision cone.";
            case BOMBER -> "An enemy that explodes on contact. Its glyph has a fuse.";
            case HUNTER -> "A fast pursuer marked by an arrowhead in high contrast.";
            case WARDEN -> "The boss guards the final exit. Its glyph carries a crown.";
            case SPIKES -> "Verified spikes. Stepping onto this tile deals damage.";
            case POISON_VENT -> "A verified vent emitting gas. Its glyph is a ring with dots.";
            case DEEP_WATER -> "Verified deep water costs an extra turn to cross.";
            case EXIT -> "An open arch marks the way out of this floor.";
            case CAUTION -> "The host suspects danger here. The hazard type is still unknown.";
            default -> throw new IllegalArgumentException("No inspector entry for " + art);
        };
    }

    private static CheckBox choice(String text, String id, boolean selected) {
        CheckBox box = new CheckBox(text);
        box.setId(id);
        box.setSelected(selected);
        box.setTextFill(Color.web(Theme.TEXT));
        return box;
    }

    private static ToggleButton phaseButton(String text, String id, ToggleGroup group) {
        ToggleButton button = new ToggleButton(text);
        button.setId(id);
        button.setToggleGroup(group);
        button.getStyleClass().add("review-control");
        return button;
    }

    private static Label heading(String text) {
        Label label = label(text, 17, Theme.TEXT);
        label.setStyle(label.getStyle() + "-fx-font-weight: bold;");
        return label;
    }

    private static Label label(String text, int size, String color) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: " + size + "px; -fx-text-fill: " + color + ";");
        return label;
    }
}
