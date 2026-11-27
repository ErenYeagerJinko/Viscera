package com.viscera.client.ui.component;

import com.viscera.client.ui.Theme;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * The frame every menu screen shares, so they read as one app: a back button, a small label
 * naming the area, the screen's title and a line saying what it is for, then the content in a
 * centred column that doesn't stretch across wide windows.
 */
public final class Page extends BorderPane {

    /** Widest the content column gets. */
    public static final double CONTENT_WIDTH = 1080;

    private final Button back = new Button("←  Back");
    private final VBox column = new VBox(20);
    private final HBox footer = new HBox(10);

    /**
     * Builds the frame.
     *
     * @param eyebrow  the small label above the title, for example "Play"
     * @param title    the screen's title
     * @param subtitle one line saying what the screen is for, or null
     * @param onBack   what the back button does
     */
    public Page(String eyebrow, String title, String subtitle, Runnable onBack) {
        back.getStyleClass().add(Theme.GHOST_CLASS);
        back.setOnAction(e -> onBack.run());
        back.setAccessibleText("Back");

        Label small = new Label(eyebrow.toUpperCase(java.util.Locale.ROOT));
        small.getStyleClass().add(Theme.EYEBROW_CLASS);
        Label heading = new Label(title);
        heading.getStyleClass().add(Theme.SCREEN_TITLE_CLASS);
        VBox titles = new VBox(2, small, heading);
        if (subtitle != null) {
            Label line = new Label(subtitle);
            line.getStyleClass().add(Theme.DIM_CLASS);
            line.setWrapText(true);
            titles.getChildren().add(line);
        }
        VBox header = new VBox(14, back, titles);
        VBox.setMargin(back, new Insets(0, 0, 0, -12)); // line the arrow up with the title

        Region headerRule = new Region();
        headerRule.setPrefHeight(1);
        headerRule.setMaxWidth(Double.MAX_VALUE);
        headerRule.setStyle("-fx-background-color: linear-gradient(to right, rgba(125, 227, 209, 0.40),"
                + " rgba(255, 255, 255, 0.08) 55%, transparent);");

        footer.setAlignment(Pos.CENTER_LEFT);
        column.getChildren().addAll(header, headerRule);
        column.setMaxWidth(CONTENT_WIDTH);
        column.setPadding(new Insets(28, 40, 28, 40));

        StackPane backdrop = new StackPane();
        java.net.URL bg = Page.class.getResource("/backgrounds/main_menu_tree_purple.png");
        if (bg != null) {
            Region art = new Region();
            art.setStyle("-fx-background-image: url('" + bg.toExternalForm()
                    + "'); -fx-background-position: center; -fx-background-size: cover;");
            art.setEffect(new GaussianBlur(10));
            backdrop.getChildren().add(art);
        }
        Region shade = new Region();
        shade.setStyle("-fx-background-color: radial-gradient(center 50% 40%, radius 75%,"
                + " rgba(11, 10, 15, 0.78) 0%, rgba(11, 10, 15, 0.96) 100%);");
        backdrop.getChildren().addAll(shade, column);
        StackPane.setAlignment(column, Pos.TOP_CENTER);
        setCenter(backdrop);
    }

    /**
     * Adds the screen's content below the title; it takes the remaining height.
     *
     * @param content the content
     * @return this page
     */
    public Page body(Node content) {
        VBox.setVgrow(content, Priority.ALWAYS);
        column.getChildren().add(content);
        return this;
    }

    /**
     * Adds a row of actions and notes along the bottom of the column.
     *
     * @param nodes buttons and labels, left to right; a null leaves a stretching gap
     * @return this page
     */
    public Page footer(Node... nodes) {
        for (Node n : nodes) {
            if (n == null) {
                Region gap = new Region();
                HBox.setHgrow(gap, Priority.ALWAYS);
                footer.getChildren().add(gap);
            } else {
                footer.getChildren().add(n);
            }
        }
        if (!column.getChildren().contains(footer)) {
            column.getChildren().add(footer);
        }
        return this;
    }

    /**
     * The back button, for focus.
     *
     * @return the button
     */
    public Button backButton() {
        return back;
    }

    /**
     * A card: a panel with a surface and an outline.
     *
     * @param spacing gap between the card's children
     * @param children what goes inside
     * @return the card
     */
    public static VBox card(double spacing, Node... children) {
        VBox card = new VBox(spacing, children);
        card.getStyleClass().add(Theme.CARD_CLASS);
        return card;
    }

    /**
     * A small heading for a group inside a card.
     *
     * @param text the heading
     * @return the label
     */
    public static Label section(String text) {
        Label label = new Label(text.toUpperCase(java.util.Locale.ROOT));
        label.getStyleClass().add(Theme.EYEBROW_CLASS);
        return label;
    }

    /**
     * A button styled as the screen's main action.
     *
     * @param text the button's text
     * @return the button
     */
    public static Button primary(String text) {
        Button b = new Button(text);
        b.getStyleClass().add(Theme.PRIMARY_CLASS);
        return b;
    }

    /**
     * A button styled as a destructive action.
     *
     * @param text the button's text
     * @return the button
     */
    public static Button danger(String text) {
        Button b = new Button(text);
        b.getStyleClass().add(Theme.DANGER_CLASS);
        return b;
    }

    /**
     * Small descriptive text.
     *
     * @param text the text
     * @return the label
     */
    public static Label hint(String text) {
        Label l = new Label(text);
        l.getStyleClass().add(Theme.HINT_CLASS);
        l.setWrapText(true);
        return l;
    }
}
