package com.viscera.client.ui.screen;

import com.viscera.client.ui.Theme;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/**
 * Temporary base for screens that aren't built yet. Shows the screen name
 * and a Back button so the menu can already be clicked through.
 */
public abstract class PlaceholderScreen implements Screen {

    private final String name;
    private final VBox root = new VBox(20);
    private final Button back = new Button("Back");

    /**
     * Creates the placeholder.
     *
     * @param screens manager used by the Back button
     * @param name    screen name shown to the player
     */
    protected PlaceholderScreen(ScreenManager screens, String name) {
        this.name = name;
        Label heading = new Label(name);
        heading.getStyleClass().add(Theme.SUBTITLE_CLASS);
        Label note = new Label("This screen is coming soon.");
        Label hint = new Label("Press Esc or Back to return.");
        hint.getStyleClass().add(Theme.HINT_CLASS);
        back.setOnAction(e -> screens.back());
        root.setAlignment(Pos.CENTER);
        root.getChildren().addAll(heading, note, back, hint);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Parent root() {
        return root;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String title() {
        return "Viscera: " + name;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void onShow() {
        back.requestFocus();
    }
}
