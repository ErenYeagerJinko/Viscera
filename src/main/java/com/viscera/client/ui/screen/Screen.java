package com.viscera.client.ui.screen;

import javafx.scene.Parent;

/**
 * One full-window screen of the client, shown by the {@link ScreenManager}.
 */
public interface Screen {

    /**
     * The root node of this screen. Should return the same node every time.
     *
     * @return the root node
     */
    Parent root();

    /**
     * Text shown in the window title while this screen is visible.
     *
     * @return the title
     */
    default String title() {
        return "Viscera: Hollow Hosts";
    }

    /**
     * Called right after the screen becomes visible. Good place to load data
     * or request focus.
     */
    default void onShow() {
    }

    /**
     * Called right before another screen replaces this one. Good place to
     * stop timers or animations.
     */
    default void onHide() {
    }
}
