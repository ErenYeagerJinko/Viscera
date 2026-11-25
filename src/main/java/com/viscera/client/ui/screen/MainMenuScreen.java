package com.viscera.client.ui.screen;

import com.viscera.client.ui.Theme;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.function.Supplier;

/**
 * The first screen after start-up: the game's logo over the cave art, Quick Play as the one
 * main action, then the other areas. Every button can be reached with Tab or the arrow keys
 * and pressed with Enter or Space.
 */
public class MainMenuScreen implements Screen {

    private final ScreenManager screens;
    private final StackPane root = new StackPane();
    private final Button quickPlay;

    /**
     * Builds the menu.
     *
     * @param screens manager used to open the other screens
     * @param onExit  called when the player picks Exit
     */
    public MainMenuScreen(ScreenManager screens, Runnable onExit) {
        this.screens = screens;

        // the cave art, softened and darkened so it sets the mood without competing with the menu
        Region art = new Region();
        URL cave = getClass().getResource("/backgrounds/main_menu_tree_purple.png");
        if (cave != null) {
            art.setStyle("-fx-background-image: url('" + cave.toExternalForm()
                    + "'); -fx-background-position: center; -fx-background-size: cover;");
            art.setEffect(new GaussianBlur(6));
        }
        Region shade = new Region();
        shade.setStyle("-fx-background-color: radial-gradient(center 50% 42%, radius 62%, "
                + "rgba(11,10,15,0.35) 0%, rgba(11,10,15,0.92) 100%), "
                + "linear-gradient(to bottom, rgba(11,10,15,0.1) 0%, rgba(11,10,15,0.85) 100%);");

        quickPlay = menuButton("Quick Play", () -> new GamePlayScreen(screens));
        quickPlay.getStyleClass().add(Theme.PRIMARY_CLASS);
        Button profiles = menuButton("Profiles", () -> new ProfileSelectScreen(screens));
        Button leaderboard = menuButton("Leaderboard", () -> new LeaderboardScreen(screens));
        Button tutorial = menuButton("How to play", () -> new TutorialScreen(screens));
        Button settings = menuButton("Settings", () -> new SettingsScreen(screens));
        Button exit = new Button("Exit");
        exit.getStyleClass().addAll(Theme.MENU_BUTTON_CLASS, Theme.GHOST_CLASS);
        exit.setOnAction(e -> onExit.run());

        VBox buttons = new VBox(10, quickPlay, profiles, leaderboard, tutorial, settings, exit);
        buttons.setAlignment(Pos.CENTER);
        buttons.setMaxWidth(320);
        VBox.setMargin(quickPlay, new Insets(0, 0, 6, 0));

        VBox column = new VBox(28, logo(), buttons);
        column.setAlignment(Pos.CENTER);

        // admin tools are for the operator, not the player: a quiet link in the corner
        Button admin = new Button("Admin");
        admin.getStyleClass().add(Theme.GHOST_CLASS);
        admin.setOnAction(e -> screens.show(new AdminScreen(screens)));
        Label hint = new Label("Arrow keys or Tab to choose  ·  Enter to select");
        hint.getStyleClass().add(Theme.HINT_CLASS);
        Region gap = new Region();
        HBox.setHgrow(gap, javafx.scene.layout.Priority.ALWAYS);
        HBox bottom = new HBox(12, hint, gap, admin);
        bottom.setAlignment(Pos.CENTER_LEFT);
        bottom.setPadding(new Insets(0, 24, 16, 28));
        bottom.setMaxHeight(Region.USE_PREF_SIZE);
        StackPane.setAlignment(bottom, Pos.BOTTOM_CENTER);

        root.getChildren().addAll(art, shade, column, bottom);
        root.setStyle("-fx-background-color: " + Theme.VOID + ";");
    }

    /** The pack's logo, or the name in type when the art isn't installed. */
    private javafx.scene.Node logo() {
        URL url = getClass().getResource("/hud-and-ui/hud-and-ui_game-logo.png");
        if (url != null) {
            ImageView logo = new ImageView(new Image(url.toExternalForm()));
            logo.setPreserveRatio(true);
            logo.setFitWidth(460);
            logo.setSmooth(true);
            logo.setAccessibleText("Viscera: Hollow Hosts");
            return logo;
        }
        Label title = new Label("VISCERA");
        title.getStyleClass().add(Theme.TITLE_CLASS);
        Label subtitle = new Label("Hollow Hosts");
        subtitle.getStyleClass().add(Theme.SUBTITLE_CLASS);
        VBox words = new VBox(4, title, subtitle);
        words.setAlignment(Pos.CENTER);
        return words;
    }

    private Button menuButton(String text, Supplier<Screen> target) {
        Button button = new Button(text);
        button.getStyleClass().add(Theme.MENU_BUTTON_CLASS);
        button.setMaxWidth(Double.MAX_VALUE);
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
