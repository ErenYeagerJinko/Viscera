package com.viscera.client.ui;

import javafx.scene.paint.Color;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * The game's colour palette and the stylesheet for all screens.
 *
 * <p>The stylesheet is built here and loaded as a {@code data:} URL. Colour is
 * never the only cue: focus also gets a thicker border and errors start with
 * a warning sign.</p>
 */
public final class Theme {

    /** Void and unknown tiles, and the window background. */
    public static final String VOID = "#0B0A0F";
    /** Verified floor. */
    public static final String FLOOR = "#3A2A33";
    /** Wall side. */
    public static final String WALL = "#1B1520";
    /** Wall top face. */
    public static final String WALL_TOP = "#5A3C4F";
    /** Shimmer of believed tiles. */
    public static final String SHIMMER = "#7DE3D1";
    /** Danger: enemies, hazards, errors. */
    public static final String DANGER = "#E8553D";
    /** The parasite, and keyboard focus. */
    public static final String PARASITE = "#E7D96B";
    /** UI text. */
    public static final String TEXT = "#E6E1EA";

    /** Class for the big game title. */
    public static final String TITLE_CLASS = "title";
    /** Class for secondary text. */
    public static final String SUBTITLE_CLASS = "subtitle";
    /** Class for error messages. */
    public static final String ERROR_CLASS = "error";
    /** Class for small hint text. */
    public static final String HINT_CLASS = "hint";
    /** Class for the main menu buttons. */
    public static final String MENU_BUTTON_CLASS = "menu-button";

    private static final String CSS = """
            .root {
                -fx-background-color: %1$s;
                -fx-font-family: "Segoe UI", "Helvetica Neue", sans-serif;
                -fx-font-size: 15px;
            }
            .label {
                -fx-text-fill: %8$s;
            }
            .title {
                -fx-font-size: 56px;
                -fx-font-weight: bold;
                -fx-text-fill: %7$s;
            }
            .subtitle {
                -fx-font-size: 20px;
                -fx-text-fill: %5$s;
            }
            .hint {
                -fx-font-size: 12px;
                -fx-opacity: 0.7;
            }
            .error {
                -fx-text-fill: %6$s;
                -fx-font-weight: bold;
            }
            .button {
                -fx-background-color: %3$s;
                -fx-text-fill: %8$s;
                -fx-border-color: %4$s;
                -fx-border-width: 1px;
                -fx-background-radius: 4px;
                -fx-border-radius: 4px;
                -fx-padding: 8px 20px;
                -fx-cursor: hand;
            }
            .button:hover {
                -fx-background-color: %2$s;
            }
            .button:focused {
                -fx-border-color: %7$s;
                -fx-border-width: 3px;
            }
            .button:armed {
                -fx-background-color: %4$s;
            }
            .button:disabled {
                -fx-opacity: 0.45;
            }
            .menu-button {
                -fx-min-width: 260px;
                -fx-font-size: 18px;
            }
            .progress-indicator > .determinate > .indicator {
                -fx-background-color: %5$s;
            }
            .progress-indicator {
                -fx-progress-color: %5$s;
            }
            .table-view, .list-view {
                -fx-background-color: %3$s;
                -fx-control-inner-background: %3$s;
                -fx-control-inner-background-alt: #241C29;
                -fx-table-cell-border-color: transparent;
                -fx-selection-bar: %4$s;
                -fx-selection-bar-non-focused: %2$s;
                -fx-border-color: %4$s;
            }
            .table-view .column-header-background, .table-view .column-header, .table-view .filler {
                -fx-background-color: #2A2030;
            }
            .table-view .column-header .label {
                -fx-text-fill: %8$s;
                -fx-font-weight: bold;
            }
            .text-field, .password-field, .combo-box {
                -fx-background-color: %3$s;
                -fx-text-fill: %8$s;
                -fx-prompt-text-fill: #8A7F90;
                -fx-border-color: %4$s;
            }
            .text-field:focused, .password-field:focused, .combo-box:focused {
                -fx-border-color: %7$s;
                -fx-border-width: 2px;
            }
            .combo-box .list-cell {
                -fx-text-fill: %8$s;
            }
            .tab-pane > .tab-header-area > .tab-header-background {
                -fx-background-color: %1$s;
            }
            .tab-pane .tab {
                -fx-background-color: #2A2030;
            }
            .tab-pane .tab:selected {
                -fx-background-color: %4$s;
            }
            .tab-pane .tab .tab-label, .check-box {
                -fx-text-fill: %8$s;
            }
            .scroll-pane, .scroll-pane > .viewport {
                -fx-background-color: transparent;
            }
            .dialog-pane {
                -fx-background-color: #201923;
            }
            .dialog-pane .label, .dialog-pane .content {
                -fx-text-fill: %8$s;
            }
            """.formatted(VOID, FLOOR, WALL, WALL_TOP, SHIMMER, DANGER, PARASITE, TEXT);

    private Theme() {
    }

    /**
     * The stylesheet as a URL that can be added to {@code Scene.getStylesheets()}.
     *
     * @return a {@code data:text/css} URL
     */
    public static String stylesheet() {
        return "data:text/css;base64," + Base64.getEncoder().encodeToString(CSS.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Turns high-contrast mode on or off for a whole window.
     *
     * @param scene        the window's scene
     * @param highContrast true to use the high-contrast look
     */
    public static void applyHighContrast(javafx.scene.Scene scene, boolean highContrast) {
        String sheet = highContrastStylesheet();
        scene.getStylesheets().remove(sheet);
        if (highContrast) {
            scene.getStylesheets().add(sheet);
        }
    }

    /**
     * The raw high-contrast CSS, mainly for tests.
     *
     * @return the stylesheet source
     */
    public static String highContrastCss() {
        return HIGH_CONTRAST_CSS;
    }

    /**
     * Extra stylesheet for high-contrast mode: white and yellow outlines on
     * black. Add it on top of {@link #stylesheet()}.
     *
     * @return a {@code data:text/css} URL
     */
    public static String highContrastStylesheet() {
        return "data:text/css;base64," + Base64.getEncoder()
                .encodeToString(HIGH_CONTRAST_CSS.getBytes(StandardCharsets.UTF_8));
    }

    private static final String HIGH_CONTRAST_CSS = """
            .root {
                -fx-background-color: #000000;
            }
            .label, .check-box, .tab .tab-label {
                -fx-text-fill: #FFFFFF;
            }
            .title, .subtitle {
                -fx-text-fill: #FFFF00;
            }
            .button {
                -fx-background-color: #000000;
                -fx-text-fill: #FFFFFF;
                -fx-border-color: #FFFFFF;
                -fx-border-width: 2px;
            }
            .button:focused, .list-view:focused, .table-view:focused, .text-field:focused {
                -fx-border-color: #FFFF00;
                -fx-border-width: 4px;
            }
            .progress-bar > .bar {
                -fx-background-color: #FFFF00;
            }
            .error {
                -fx-text-fill: #FFFF00;
            }
            """;

    /**
     * The raw CSS text, mainly for tests.
     *
     * @return the stylesheet source
     */
    public static String css() {
        return CSS;
    }

    /**
     * Converts a palette entry to a JavaFX colour, for canvas drawing.
     *
     * @param hex one of the palette constants
     * @return the colour
     */
    public static Color color(String hex) {
        return Color.web(hex);
    }
}
