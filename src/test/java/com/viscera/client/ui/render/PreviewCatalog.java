package com.viscera.client.ui.render;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/** Keyboard-accessible selection of the map artwork included in the preview. */
final class PreviewCatalog {
    private static final int ICON_SIZE = 48;

    private enum Category {
        HOSTS("Hosts", GameArt.PARASITE, GameArt.GUARD, GameArt.BAT, GameArt.SCOUT, GameArt.MEDIC),
        ENEMIES("Enemies", GameArt.CRAWLER, GameArt.SENTRY, GameArt.BOMBER, GameArt.HUNTER, GameArt.WARDEN),
        TERRAIN("Terrain", GameArt.SPIKES, GameArt.POISON_VENT, GameArt.DEEP_WATER, GameArt.EXIT, GameArt.CAUTION);

        final String label;
        final List<GameArt> art;

        Category(String label, GameArt... art) {
            this.label = label;
            this.art = List.of(art);
        }
    }

    private static final String CSS = """
            .catalog-group {
                -fx-font-size: 13px;
                -fx-font-weight: bold;
                -fx-text-fill: #c6b8c8;
                -fx-padding: 4 14;
                -fx-background-color: #19151e;
                -fx-border-color: transparent;
                -fx-background-radius: 3;
                -fx-border-radius: 3;
                -fx-cursor: hand;
            }
            .catalog-group:hover { -fx-background-color: #332a39; }
            .catalog-group:selected {
                -fx-text-fill: #9ae9d7;
                -fx-background-color: #21322f;
                -fx-border-color: #4c7067;
            }
            .catalog-group:focused {
                -fx-border-color: #f3dfa0;
                -fx-border-width: 2;
                -fx-padding: 3 13;
            }
            .catalog-item {
                -fx-background-color: #211c26;
                -fx-background-radius: 5;
                -fx-border-radius: 5;
                -fx-border-color: #423746;
                -fx-border-width: 1;
                -fx-padding: 7 10;
                -fx-text-fill: #f3edf1;
                -fx-font-size: 14px;
                -fx-graphic-text-gap: 10;
                -fx-cursor: hand;
            }
            .catalog-item:hover {
                -fx-background-color: #302735;
                -fx-border-color: #736174;
            }
            .catalog-item:selected {
                -fx-background-color: #233332;
                -fx-border-color: #7de3d1;
                -fx-font-weight: bold;
            }
            .catalog-item:focused {
                -fx-border-color: #f3dfa0;
                -fx-border-width: 2;
                -fx-padding: 6 9;
            }
            """;
    private static final String STYLESHEET = "data:text/css;base64,"
            + Base64.getEncoder().encodeToString(CSS.getBytes(StandardCharsets.UTF_8));

    private Category browsing = Category.HOSTS;
    private GameArt previousSelection;

    Parent build(Map<GameArt, Image> images, GameArt selected, boolean highContrast,
                 Consumer<GameArt> onSelect) {
        if (selected != previousSelection) {
            for (Category category : Category.values()) {
                if (category.art.contains(selected)) {
                    browsing = category;
                    break;
                }
            }
            previousSelection = selected;
        }
        HBox tabs = new HBox(4);
        StackPane tray = new StackPane();
        ToggleGroup categories = new ToggleGroup();
        VBox catalog = new VBox(7, tabs, tray);
        catalog.getStylesheets().add(STYLESHEET);
        for (Category group : Category.values()) {
            ToggleButton tab = new ToggleButton(group.label);
            tab.setId("category-" + group.name());
            tab.getStyleClass().add("catalog-group");
            tab.setToggleGroup(categories);
            tab.setOnAction(event -> {
                tab.setSelected(true);
                browsing = group;
                tray.getChildren().setAll(row(group.art, images, selected, highContrast, onSelect));
            });
            tabs.getChildren().add(tab);
            if (group == browsing) {
                tab.setSelected(true);
                tray.getChildren().setAll(row(group.art, images, selected, highContrast, onSelect));
            }
        }
        return catalog;
    }

    private static HBox row(List<GameArt> entries, Map<GameArt, Image> images, GameArt selected,
                            boolean highContrast, Consumer<GameArt> onSelect) {
        ToggleGroup selection = new ToggleGroup();
        HBox row = new HBox(8);
        row.setAlignment(Pos.CENTER_LEFT);
        for (GameArt art : entries) {
            ToggleButton button = new ToggleButton(displayName(art), icon(images.get(art), art, highContrast));
            button.setId("catalog-" + art.name());
            button.getStyleClass().add("catalog-item");
            button.setToggleGroup(selection);
            button.setSelected(art == selected);
            button.setAlignment(Pos.CENTER_LEFT);
            button.setPrefWidth(130);
            button.setMaxWidth(Double.MAX_VALUE);
            button.setOnAction(event -> {
                Scene scene = button.getScene();
                boolean focused = button.isFocused();
                button.setSelected(true);
                onSelect.accept(art);
                if (focused && scene != null && button.getScene() == null) {
                    Node replacement = scene.lookup("#" + button.getId());
                    if (replacement != null) {
                        replacement.requestFocus();
                    }
                }
            });
            HBox.setHgrow(button, Priority.ALWAYS);
            row.getChildren().add(button);
        }
        return row;
    }

    private static Node icon(Image image, GameArt art, boolean highContrast) {
        if (highContrast) {
            Canvas canvas = new Canvas(ICON_SIZE, ICON_SIZE);
            MapGlyph.valueOf(art.name()).draw(canvas.getGraphicsContext2D(), 0, 0, ICON_SIZE);
            return canvas;
        }
        ImageView sprite = new ImageView(image);
        sprite.setPreserveRatio(true);
        sprite.setFitWidth(ICON_SIZE);
        sprite.setFitHeight(ICON_SIZE);
        sprite.setSmooth(false);
        StackPane tile = new StackPane(sprite);
        tile.setMinSize(ICON_SIZE, ICON_SIZE);
        tile.setPrefSize(ICON_SIZE, ICON_SIZE);
        tile.setMaxSize(ICON_SIZE, ICON_SIZE);
        return tile;
    }

    static String displayName(GameArt art) {
        String name = art.name().toLowerCase(Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }
}
