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
    public static final double CONTENT_WIDTH = 1100;

    private final Button back = new Button("←  Back");
    private final VBox column = new VBox(16);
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
        back.setStyle("-fx-padding: 7px 16px; -fx-font-size: 13.5px;");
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
        Region headerGap = new Region();
        HBox.setHgrow(headerGap, Priority.ALWAYS);
        HBox header = new HBox(16, titles, headerGap, back);
        header.setAlignment(Pos.TOP_LEFT);

        Region headerRule = rule();

        footer.setAlignment(Pos.CENTER_LEFT);
        footer.setPadding(new Insets(10, 0, 0, 0));
        footer.setStyle("-fx-border-color: rgba(255, 255, 255, 0.06) transparent transparent transparent;"
                + " -fx-border-width: 1px 0 0 0;");
        column.getChildren().addAll(header, headerRule);
        column.setMaxWidth(CONTENT_WIDTH);
        column.setPadding(new Insets(24, 40, 20, 40));

        StackPane backdrop = backdrop(column);
        StackPane.setAlignment(column, Pos.TOP_CENTER);
        setCenter(backdrop);
    }

    /**
     * Wraps page content over the darkened, blurred cavern backdrop shared across menu screens.
     *
     * @param content foreground layout node
     * @return layered backdrop container
     */
    public static StackPane backdrop(Node content) {
        StackPane backdrop = new StackPane();
        String bgName = com.viscera.client.ui.state.ClientSettings.shared().menuBackground();
        java.net.URL bg = com.viscera.client.ui.ResourceLoader.url(Page.class, "/backgrounds/" + bgName);
        if (bg == null) {
            bg = com.viscera.client.ui.ResourceLoader.url(Page.class, "/backgrounds/main_menu_tree_purple.png");
        }
        if (bg != null) {
            Region art = new Region();
            art.setStyle("-fx-background-image: url('" + bg.toExternalForm()
                    + "'); -fx-background-position: center; -fx-background-size: cover;");
            art.setEffect(new GaussianBlur(4.5));
            backdrop.getChildren().add(art);
        }
        Region shade = new Region();
        shade.setStyle("-fx-background-color: radial-gradient(center 50% 42%, radius 78%,"
                + " rgba(11, 10, 15, 0.54) 0%, rgba(11, 10, 15, 0.90) 100%);");
        backdrop.getChildren().addAll(shade, content);
        return backdrop;
    }

    /**
     * A 1px tapered teal-to-transparent hairline divider for headers and card sections.
     *
     * @return the divider node
     */
    public static Region rule() {
        Region divider = new Region();
        divider.setPrefHeight(1);
        divider.setMaxWidth(Double.MAX_VALUE);
        divider.setStyle("-fx-background-color: linear-gradient(to right, rgba(125, 227, 209, 0.40),"
                + " rgba(255, 255, 255, 0.08) 55%, transparent);");
        return divider;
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

    /**
     * Centered empty-state message for tables and lists with no items yet.
     *
     * @param heading short primary statement
     * @param detail  helpful explanation shown underneath
     * @return centered vertical box
     */
    public static VBox emptyState(String heading, String detail) {
        Label first = new Label(heading);
        first.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #F2ECE8;");
        first.setWrapText(true);
        first.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        first.setAlignment(Pos.CENTER);
        first.setMaxWidth(Double.MAX_VALUE);

        Label second = new Label(detail);
        second.getStyleClass().add(Theme.DIM_CLASS);
        second.setWrapText(true);
        second.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        second.setAlignment(Pos.CENTER);
        second.setMaxWidth(Double.MAX_VALUE);

        VBox box = new VBox(8, first, second);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(24));
        box.setMaxWidth(440);
        return box;
    }
}
