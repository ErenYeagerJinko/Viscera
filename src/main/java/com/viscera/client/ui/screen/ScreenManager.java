package com.viscera.client.ui.screen;

import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Switches between screens and keeps a history so screens can go back.
 *
 * <p>All methods must be called on the JavaFX thread.</p>
 */
public class ScreenManager {

    private final Consumer<Parent> rootSink;
    private final Consumer<String> titleSink;
    private final Deque<Screen> history = new ArrayDeque<>();
    private Screen current;

    /**
     * Creates a manager that hands screen roots and titles to the given callbacks.
     * Mainly useful for tests; the app uses {@link #forStage(Stage, Scene)}.
     *
     * @param rootSink  receives the root of each screen that is shown
     * @param titleSink receives the title of each screen that is shown
     */
    public ScreenManager(Consumer<Parent> rootSink, Consumer<String> titleSink) {
        this.rootSink = Objects.requireNonNull(rootSink);
        this.titleSink = Objects.requireNonNull(titleSink);
    }

    /**
     * Creates a manager that shows screens in a scene and updates the stage
     * title. Pressing Escape goes back when there is a screen to go back to.
     *
     * @param stage the window
     * @param scene the scene whose root is replaced
     * @return the manager
     */
    public static ScreenManager forStage(Stage stage, Scene scene) {
        // the window behind every screen is the game's dark background, never the default white
        scene.setFill(javafx.scene.paint.Color.web(com.viscera.client.ui.Theme.VOID));
        ScreenManager manager = new ScreenManager(scene::setRoot, stage::setTitle);
        scene.addEventHandler(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE && manager.canGoBack()) {
                manager.back();
                event.consume();
            }
        });
        return manager;
    }

    /**
     * Shows a screen and remembers the current one so {@link #back()} can return to it.
     *
     * @param screen the screen to show
     */
    public void show(Screen screen) {
        if (current != null) {
            history.push(current);
        }
        switchTo(screen);
    }

    /**
     * Shows a screen and forgets the history, for example when returning to
     * the main menu after a run.
     *
     * @param screen the screen to show
     */
    public void reset(Screen screen) {
        history.clear();
        switchTo(screen);
    }

    /**
     * Shows a screen in place of the current one without adding to the history.
     *
     * @param screen the screen to show
     */
    public void replace(Screen screen) {
        switchTo(screen);
    }

    /**
     * Returns to the previous screen, if there is one.
     *
     * @return true if it went back
     */
    public boolean back() {
        if (history.isEmpty()) {
            return false;
        }
        switchTo(history.pop());
        return true;
    }

    /**
     * Whether {@link #back()} would do anything.
     *
     * @return true when there is a previous screen
     */
    public boolean canGoBack() {
        return !history.isEmpty();
    }

    /**
     * The screen that is visible right now.
     *
     * @return the current screen, or empty before the first one is shown
     */
    public Optional<Screen> current() {
        return Optional.ofNullable(current);
    }

    /** How long a new screen takes to fade in. */
    static final javafx.util.Duration FADE_IN = javafx.util.Duration.millis(220);

    private void switchTo(Screen screen) {
        Objects.requireNonNull(screen, "screen");
        if (current != null) {
            current.onHide();
        }
        current = screen;
        Parent root = screen.root();
        if (root == null) {
            rootSink.accept(null);
        } else if (javafx.application.Platform.isFxApplicationThread()
                && !com.viscera.client.ui.state.ClientSettings.shared().reducedMotion()) {
            // the new screen fades in rather than snapping on; reduced motion shows it at once
            root.setOpacity(0);
            javafx.animation.FadeTransition fade = new javafx.animation.FadeTransition(FADE_IN, root);
            fade.setToValue(1);
            fade.play();
            rootSink.accept(root);
        } else {
            root.setOpacity(1);
            rootSink.accept(root);
        }
        titleSink.accept(screen.title());
        if (javafx.application.Platform.isFxApplicationThread()) {
            com.viscera.client.ui.audio.SoundEffects.stop();
            if (!(screen instanceof GamePlayScreen)) {
                com.viscera.client.ui.audio.MusicPlayer.play(screen instanceof RunSummaryScreen
                        ? "bgm_summary_ambient" : "bgm_main_menu");
            }
        }
        screen.onShow();
    }
}
