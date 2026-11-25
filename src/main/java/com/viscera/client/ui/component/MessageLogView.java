package com.viscera.client.ui.component;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;

import java.util.List;

/** Scrollable list of events reported to the player, newest at the bottom. */
public final class MessageLogView extends ScrollPane {

    /** How many lines are kept before the oldest are dropped. */
    public static final int MAX_LINES = 200;

    private final VBox lines = new VBox(4);

    /** Displays messages in chronological order.
     * @param messages starting messages, oldest first
     */
    public MessageLogView(List<String> messages) {
        lines.setPadding(new Insets(8, 14, 8, 14));
        setContent(lines);
        setAccessibleText("Message log");
        setFitToWidth(true);
        setHbarPolicy(ScrollBarPolicy.NEVER);
        getStyleClass().add(com.viscera.client.ui.Theme.CARD_CLASS);
        setStyle("-fx-padding: 0; -fx-background-radius: 10px; -fx-border-radius: 10px;");
        setPrefHeight(86);
        messages.forEach(this::add);
    }

    /**
     * Adds a line at the bottom and scrolls to it.
     *
     * @param message text to add; blank text is ignored
     */
    public void add(String message) {
        if (message == null || message.isBlank()) {
            return;
        }
        // the newest line is bright; earlier ones step back so the eye lands on what just happened
        lines.getChildren().forEach(old -> old.getStyleClass().setAll("label", com.viscera.client.ui.Theme.DIM_CLASS));
        Label label = new Label(message);
        label.setWrapText(true);
        label.setStyle("-fx-font-size: 14px;");
        lines.getChildren().add(label);
        if (lines.getChildren().size() > MAX_LINES) {
            lines.getChildren().remove(0, lines.getChildren().size() - MAX_LINES);
        }
        // scroll after the new line has been laid out
        Platform.runLater(() -> setVvalue(getVmax()));
    }
}
