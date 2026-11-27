package com.viscera.client.ui.component;

import com.viscera.client.ui.input.GameAction;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.GridPane;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * On-screen arrow pad so the game can be played with the mouse only. It is laid out like
 * the arrow keys, two rows high, so it fits under the HUD at the default window size;
 * skipping a turn is the HUD's Skip button.
 */
public final class VirtualDpad extends GridPane {

    /** Width and height of each button in pixels. */
    public static final double BUTTON_SIZE = 40;

    private final Map<GameAction, Button> buttons = new EnumMap<>(GameAction.class);

    /**
     * Builds the pad.
     *
     * @param onAction called with the pressed action
     */
    public VirtualDpad(Consumer<GameAction> onAction) {
        Objects.requireNonNull(onAction, "onAction");
        setHgap(4);
        setVgap(4);
        setAlignment(Pos.CENTER);
        add(button(GameAction.MOVE_UP, "▲", onAction), 1, 0);
        add(button(GameAction.MOVE_LEFT, "◀", onAction), 0, 1);
        add(button(GameAction.MOVE_DOWN, "▼", onAction), 1, 1);
        add(button(GameAction.MOVE_RIGHT, "▶", onAction), 2, 1);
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

    private Button button(GameAction action, String symbol, Consumer<GameAction> onAction) {
        Button button = new Button(symbol);
        button.setMinSize(BUTTON_SIZE, BUTTON_SIZE);
        button.setPrefSize(BUTTON_SIZE, BUTTON_SIZE);
        button.setStyle("-fx-padding: 0; -fx-font-size: 14px;");
        button.setFocusTraversable(false);
        button.setTooltip(new Tooltip(action.label()));
        button.setAccessibleText(action.label());
        button.setOnAction(e -> onAction.accept(action));
        buttons.put(action, button);
        return button;
    }
}
