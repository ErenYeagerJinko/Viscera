package com.viscera.client.ui.screen;

import com.viscera.client.ui.Theme;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.util.function.Supplier;

/**
 * The first screen after start-up. Every button can be reached with Tab or
 * the arrow keys and pressed with Enter or Space.
 */
public class MainMenuScreen implements Screen {

    private final ScreenManager screens;
    private final VBox root = new VBox(12);
    private final Button quickPlay;

    /**
     * Builds the menu.
     *
     * @param screens manager used to open the other screens
     * @param onExit  called when the player picks Exit
     */
    public MainMenuScreen(ScreenManager screens, Runnable onExit) {
        this.screens = screens;
        var cave = getClass().getResource("/backgrounds/main_menu_tree_purple.png");
        if (cave != null) {
            root.setStyle("-fx-background-image: url('" + cave.toExternalForm()
                    + "'); -fx-background-position: center; -fx-background-size: cover;");
        }

        Label title = new Label("VISCERA");
        title.getStyleClass().add(Theme.TITLE_CLASS);
        Label subtitle = new Label("Hollow Hosts");
        subtitle.getStyleClass().add(Theme.SUBTITLE_CLASS);
        VBox.setMargin(subtitle, new Insets(0, 0, 24, 0));

        quickPlay = menuButton("Quick Play", () -> new GamePlayScreen(screens));
        Button profiles = menuButton("Profiles", () -> new ProfileSelectScreen(screens));
        Button leaderboard = menuButton("Leaderboard", () -> new LeaderboardScreen(screens));
        Button tutorial = menuButton("Tutorial", () -> new TutorialScreen(screens));
        Button settings = menuButton("Settings", () -> new SettingsScreen(screens));
        Button admin = menuButton("Admin Login", () -> new AdminScreen(screens));
        Button exit = new Button("Exit");
        exit.getStyleClass().add(Theme.MENU_BUTTON_CLASS);
        exit.setOnAction(e -> onExit.run());

        Label hint = new Label("Arrow keys or Tab to choose, Enter to select");
        hint.getStyleClass().add(Theme.HINT_CLASS);
        VBox.setMargin(hint, new Insets(24, 0, 0, 0));

        root.setAlignment(Pos.CENTER);
        root.getChildren().addAll(title, subtitle, quickPlay, profiles, leaderboard, tutorial, settings, admin,
                exit, hint);
    }

    private Button menuButton(String text, Supplier<Screen> target) {
        Button button = new Button(text);
        button.getStyleClass().add(Theme.MENU_BUTTON_CLASS);
        button.setOnAction(e -> screens.show(target.get()));
        return button;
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
    public void onShow() {
        quickPlay.requestFocus();
    }
}
