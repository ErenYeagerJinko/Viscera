package com.viscera.client;

import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.util.Duration;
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
        StackPane hostPane = new StackPane();
        StackPane screenSlot = new StackPane();
        Label fsHint = new Label("Press F11 to exit fullscreen");
        fsHint.setMouseTransparent(true);
        fsHint.setStyle("-fx-font-size: 11px; -fx-text-fill: #E6E1EA; "
                + "-fx-background-color: rgba(11, 10, 15, 0.78); -fx-background-radius: 4px; "
                + "-fx-border-color: rgba(255, 255, 255, 0.14); -fx-border-radius: 4px; "
                + "-fx-padding: 3px 10px;");
        fsHint.setVisible(false);
        StackPane.setAlignment(fsHint, Pos.TOP_CENTER);
        StackPane.setMargin(fsHint, new Insets(8, 0, 0, 0));
        hostPane.getChildren().addAll(screenSlot, fsHint);

        PauseTransition hideFsHint = new PauseTransition(Duration.seconds(1.8));
        hideFsHint.setOnFinished(e -> fsHint.setVisible(false));
        Runnable showFsHint = () -> {
            fsHint.setVisible(true);
            hideFsHint.playFromStart();
        };

        Scene scene = new Scene(hostPane, width, height);
        scene.setFill(javafx.scene.paint.Color.web(Theme.VOID));
        scene.getStylesheets().add(Theme.stylesheet());
        Theme.applyHighContrast(scene, ClientSettings.shared().highContrast());
        Theme.applyButtonTheme(scene, ClientSettings.shared().buttonTheme());

        screens = new ScreenManager(root -> screenSlot.getChildren().setAll((Node) root), primaryStage::setTitle);
        scene.addEventHandler(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE && screens.canGoBack()) {
                screens.back();
                event.consume();
            }
        });
        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.F11) {
                primaryStage.setFullScreen(!primaryStage.isFullScreen());
                event.consume();
            }
        });

        scene.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            if (event.getTarget() instanceof javafx.scene.control.ButtonBase)
                com.viscera.client.ui.audio.SoundEffects.playPack("ui/ui_select.mp3");
        });
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(960);
        primaryStage.setMinHeight(540);
        primaryStage.setResizable(true);
        primaryStage.setFullScreenExitKeyCombination(KeyCombination.NO_MATCH);
        primaryStage.setFullScreenExitHint("");
        primaryStage.fullScreenProperty().addListener((obs, wasFs, isFs) -> {
            if (isFs) {
                showFsHint.run();
            } else {
                hideFsHint.stop();
                fsHint.setVisible(false);
            }
        });
        primaryStage.setOnCloseRequest(event -> {
            if (!confirmExit(primaryStage)) {
                event.consume();
            }
        });
        primaryStage.setFullScreen(true);
        screens.reset(new MainMenuScreen(screens, () -> {
            if (confirmExit(primaryStage)) {
                Platform.exit();
            }
        }));
        primaryStage.show();
        if (primaryStage.isFullScreen()) {
            showFsHint.run();
        }
    }

    private static boolean confirmExit(Stage owner) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Are you sure you want to exit Viscera?",
                ButtonType.CANCEL, ButtonType.OK);
        confirm.initOwner(owner);
        confirm.setTitle("Exit Viscera");
        confirm.setHeaderText(null);
        confirm.getDialogPane().getStylesheets().add(Theme.stylesheet());
        ((Button) confirm.getDialogPane().lookupButton(ButtonType.OK)).setText("Exit");
        ((Button) confirm.getDialogPane().lookupButton(ButtonType.CANCEL)).setDefaultButton(true);
        ((Button) confirm.getDialogPane().lookupButton(ButtonType.OK)).setDefaultButton(false);
        return confirm.showAndWait().filter(b -> b == ButtonType.OK).isPresent();
    }

    /** Releases the current screen's animation and stops the game server when the window closes. */
    @Override public void stop() {
        com.viscera.client.ui.audio.MusicPlayer.stop();
        com.viscera.client.ui.audio.SoundEffects.stop();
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


