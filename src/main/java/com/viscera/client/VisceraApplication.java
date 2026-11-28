package com.viscera.client;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.geometry.Rectangle2D;
import javafx.stage.Stage;
import com.viscera.client.api.ServerConnection;
import com.viscera.client.ui.Theme;
import com.viscera.client.ui.screen.MainMenuScreen;
import com.viscera.client.ui.screen.Screen;
import com.viscera.client.ui.screen.ScreenManager;
import com.viscera.client.ui.state.ClientSettings;

/**
 * Desktop client. Starts the local game server in the background as soon as
 * the window opens, so a run can begin as quickly as possible.
 */
public class VisceraApplication extends Application {
    private ScreenManager screens;

    /** Creates the JavaFX application. */
    public VisceraApplication() { }

    /** Opens the main menu. */
    @Override
    public void start(Stage primaryStage) {
        ClientSettings.loadShared();
        ServerConnection.startInBackground(Platform::runLater);
        Rectangle2D bounds = javafx.stage.Screen.getPrimary().getVisualBounds();
        double width = Math.min(1280, bounds.getWidth() * 0.92);
        double height = Math.min(720, bounds.getHeight() * 0.88);
        Scene scene = new Scene(new StackPane(), width, height);
        scene.getStylesheets().add(Theme.stylesheet());
        Theme.applyHighContrast(scene, ClientSettings.shared().highContrast());
        Theme.applyButtonTheme(scene, ClientSettings.shared().buttonTheme());
        screens = ScreenManager.forStage(primaryStage, scene);
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(960);
        primaryStage.setMinHeight(540);
        primaryStage.setResizable(true);
        primaryStage.setFullScreen(true);
        screens.reset(new MainMenuScreen(screens, Platform::exit));
        primaryStage.show();
    }

    /** Releases the current screen's animation and stops the game server when the window closes. */
    @Override public void stop() {
        ClientSettings.saveShared();
        if (screens != null) screens.current().ifPresent(Screen::onHide);
        ServerConnection.stop();
    }

    /** Starts the desktop client.
     * @param args JavaFX launch arguments
     */
    public static void main(String[] args) {
        launch(args);
    }
}


