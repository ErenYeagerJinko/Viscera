package com.viscera.client.ui.component;

import com.viscera.client.ui.input.GameAction;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.GridPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * On-screen circular arrow pad enclosed in an outer glass circle so the game can
 * be played with mouse/touch while floating in the bottom-right corner.
 */
public final class VirtualDpad extends GridPane {

    /** Diameter of each circular movement button in pixels. */
    public static final double BUTTON_SIZE = 42;
    private static final double OUTER_SIZE = 166;

    private static final String GLASS_IDLE =
            "-fx-background-color: rgba(255, 255, 255, 0.08); "
            + "-fx-border-color: rgba(255, 255, 255, 0.38); "
            + "-fx-border-width: 2px; "
            + "-fx-background-radius: 999px; "
            + "-fx-border-radius: 999px; "
            + "-fx-padding: 0;";

    private static final String GLASS_HOVER =
            "-fx-background-color: rgba(255, 255, 255, 0.18); "
            + "-fx-border-color: rgba(255, 255, 255, 0.65); "
            + "-fx-border-width: 2px; "
            + "-fx-background-radius: 999px; "
            + "-fx-border-radius: 999px; "
            + "-fx-padding: 0;";

    private final Map<GameAction, Button> buttons = new EnumMap<>(GameAction.class);

    /**
     * Builds the enclosed circular diamond movement pad.
     *
     * @param onAction called with the pressed action
     */
    public VirtualDpad(Consumer<GameAction> onAction) {
        Objects.requireNonNull(onAction, "onAction");
        setHgap(6);
        setVgap(6);
        setPadding(new Insets(10));
        setAlignment(Pos.CENTER);
        setMinSize(OUTER_SIZE, OUTER_SIZE);
        setPrefSize(OUTER_SIZE, OUTER_SIZE);
        setMaxSize(OUTER_SIZE, OUTER_SIZE);
        setStyle("-fx-background-color: rgba(255, 255, 255, 0.05); "
                + "-fx-border-color: rgba(255, 255, 255, 0.28); "
                + "-fx-border-width: 2px; "
                + "-fx-background-radius: 999px; "
                + "-fx-border-radius: 999px;");
        add(button(GameAction.MOVE_UP, "M12 4 L4 13 H9 V20 H15 V13 H20 Z", onAction), 1, 0);
        add(button(GameAction.MOVE_LEFT, "M4 12 L13 4 V9 H20 V15 H13 V20 Z", onAction), 0, 1);
        add(button(GameAction.MOVE_RIGHT, "M20 12 L11 4 V9 H4 V15 H11 V20 Z", onAction), 2, 1);
        add(button(GameAction.MOVE_DOWN, "M12 20 L4 11 H9 V4 H15 V11 H20 Z", onAction), 1, 2);
        setAccessibleText("Movement pad");
    }

    /**
     * The button for an action, for example to disable it while a request is running.
     *
     * @param action one of the move actions
     * @return the button, or {@code null} if the pad has no button for that action
     */
    public Button buttonFor(GameAction action) {
        return buttons.get(action);
    }

    private Button button(GameAction action, String svgData, Consumer<GameAction> onAction) {
        SVGPath icon = new SVGPath();
        icon.setContent(svgData);
        icon.setFill(Color.rgb(255, 255, 255, 0.78));
        icon.setScaleX(0.85);
        icon.setScaleY(0.85);

        Button button = new Button();
        button.setGraphic(icon);
        button.setMinSize(BUTTON_SIZE, BUTTON_SIZE);
        button.setPrefSize(BUTTON_SIZE, BUTTON_SIZE);
        button.setMaxSize(BUTTON_SIZE, BUTTON_SIZE);
        button.setStyle(GLASS_IDLE);
        button.setOnMouseEntered(e -> button.setStyle(GLASS_HOVER));
        button.setOnMouseExited(e -> button.setStyle(GLASS_IDLE));
        button.setFocusTraversable(false);
        button.setTooltip(new Tooltip(action.label()));
        button.setAccessibleText(action.label());
        button.setOnAction(e -> onAction.accept(action));
        buttons.put(action, button);
        return button;
    }
}
