package com.viscera.client.ui;

import javafx.scene.paint.Color;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * The game's colour palette and the stylesheet for all screens.
 *
 * <p>The stylesheet is built here and loaded as a {@code data:} URL. It is one small design
 * system: three surface levels for depth, three text levels, one accent (the parasite's yellow)
 * kept for the main action and keyboard focus, and a handful of component classes that every
 * screen shares. Colour is never the only cue: focus also gets a thicker outline and errors
 * start with a warning sign.</p>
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

    /** Panels and cards: the first level above the background. */
    public static final String SURFACE = "#15111A";
    /** Controls and raised parts of a panel. */
    public static final String SURFACE_RAISED = "#1F1925";
    /** Hovered controls. */
    public static final String SURFACE_HOVER = "#2A2131";
    /** Quiet outlines between surfaces. */
    public static final String BORDER = "#31263A";
    /** Secondary text: labels and descriptions. */
    public static final String TEXT_DIM = "#ABA1B5";
    /** Tertiary text: hints and captions. */
    public static final String TEXT_MUTED = "#7D7388";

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
    /** Class for a screen's title in its header. */
    public static final String SCREEN_TITLE_CLASS = "screen-title";
    /** Class for the small label above a title or a group of settings. */
    public static final String EYEBROW_CLASS = "eyebrow";
    /** Class for secondary, descriptive text. */
    public static final String DIM_CLASS = "dim";
    /** Class for a panel with a surface and an outline. */
    public static final String CARD_CLASS = "card";
    /** Class for the one main action of a screen. */
    public static final String PRIMARY_CLASS = "primary";
    /** Class for an action that destroys something. */
    public static final String DANGER_CLASS = "danger";
    /** Class for a quiet, borderless button such as Back. */
    public static final String GHOST_CLASS = "ghost";
    /** Class for a small rounded tag. */
    public static final String CHIP_CLASS = "chip";

    private static final String CSS = """
            .root {
                -fx-background-color: radial-gradient(center 50%% 0%%, radius 95%%, #1A1320 0%%, %1$s 70%%);
                -fx-font-family: "Segoe UI", "Helvetica Neue", sans-serif;
                -fx-font-size: 15px;
                -fx-focus-color: %7$s;
                -fx-faint-focus-color: transparent;
                -fx-accent: %7$s;
            }
            .label {
                -fx-text-fill: %8$s;
            }

            /* ---- type ---- */
            .title {
                -fx-font-size: 56px;
                -fx-font-weight: bold;
                -fx-text-fill: %7$s;
            }
            .screen-title {
                -fx-font-size: 30px;
                -fx-font-weight: bold;
                -fx-text-fill: %8$s;
            }
            .subtitle {
                -fx-font-size: 19px;
                -fx-text-fill: %5$s;
            }
            .eyebrow {
                -fx-font-size: 12px;
                -fx-font-weight: bold;
                -fx-text-fill: %5$s;
            }
            .dim {
                -fx-text-fill: %13$s;
            }
            .hint {
                -fx-font-size: 12.5px;
                -fx-text-fill: %14$s;
            }
            .error {
                -fx-text-fill: %6$s;
                -fx-font-weight: bold;
            }

            /* ---- surfaces ---- */
            .card {
                -fx-background-color: rgba(17, 13, 22, 0.88);
                -fx-background-radius: 10px;
                -fx-border-color: rgba(255, 255, 255, 0.08);
                -fx-border-width: 1px;
                -fx-border-radius: 10px;
                -fx-padding: 20px;
                -fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.45), 18, 0.12, 0, 6);
            }
            .chip {
                -fx-background-color: rgba(31, 25, 37, 0.90);
                -fx-background-radius: 6px;
                -fx-border-color: rgba(255, 255, 255, 0.10);
                -fx-border-radius: 6px;
                -fx-padding: 3px 10px;
                -fx-font-size: 12.5px;
                -fx-text-fill: %13$s;
            }

            /* ---- buttons: forged dark-fantasy obsidian & crimson-gold plates ---- */
            .button {
                -fx-background-color:
                        #09070C,
                        linear-gradient(to bottom, rgba(255, 255, 255, 0.14), rgba(255, 255, 255, 0.03)),
                        linear-gradient(to bottom, #261E30, #16111D);
                -fx-background-insets: 0, 1, 2;
                -fx-background-radius: 3px, 2px, 2px;
                -fx-text-fill: %8$s;
                -fx-font-weight: bold;
                -fx-padding: 9px 20px;
                -fx-cursor: hand;
                -fx-border-color: transparent;
                -fx-border-width: 0;
                -fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.55), 10, 0.15, 0, 3);
            }
            .button:hover {
                -fx-background-color:
                        #09070C,
                        linear-gradient(to bottom, rgba(125, 227, 209, 0.65), rgba(125, 227, 209, 0.18)),
                        linear-gradient(to bottom, #31273E, #1D1626);
                -fx-effect: dropshadow(gaussian, rgba(125, 227, 209, 0.22), 14, 0.2, 0, 2);
            }
            .button:armed {
                -fx-background-color:
                        #060508,
                        rgba(125, 227, 209, 0.35),
                        linear-gradient(to bottom, #15101C, #1D1626);
                -fx-translate-y: 1px;
            }
            .button:focused {
                -fx-background-color:
                        #09070C,
                        linear-gradient(to bottom, rgba(231, 217, 107, 0.85), rgba(231, 217, 107, 0.30)),
                        linear-gradient(to bottom, #2E2439, #1A1422);
            }
            .button:disabled {
                -fx-opacity: 0.38;
            }
            .button.primary {
                -fx-background-color:
                        #120608,
                        linear-gradient(to bottom, #E5C878, #8A6A28),
                        linear-gradient(to bottom, #7B1A24, #470B12);
                -fx-background-insets: 0, 1, 2;
                -fx-background-radius: 3px, 2px, 2px;
                -fx-text-fill: #F5EFEA;
                -fx-font-weight: bold;
                -fx-effect: dropshadow(gaussian, rgba(160, 32, 46, 0.40), 16, 0.2, 0, 3);
            }
            .button.primary:hover {
                -fx-background-color:
                        #120608,
                        linear-gradient(to bottom, #FCE7A2, #B8913E),
                        linear-gradient(to bottom, #96222E, #5B1018);
                -fx-text-fill: #FFFFFF;
                -fx-effect: dropshadow(gaussian, rgba(229, 200, 120, 0.38), 20, 0.25, 0, 3);
            }
            .button.primary:armed {
                -fx-background-color:
                        #120608,
                        #B8913E,
                        linear-gradient(to bottom, #420A10, #5E121A);
                -fx-translate-y: 1px;
            }
            .button.primary:focused {
                -fx-background-color:
                        #120608,
                        linear-gradient(to bottom, #FFF3C4, #D4AE54),
                        linear-gradient(to bottom, #8A1E29, #4F0E15);
            }
            .button.danger {
                -fx-background-color:
                        #0C0607,
                        linear-gradient(to bottom, rgba(232, 85, 61, 0.55), rgba(232, 85, 61, 0.18)),
                        linear-gradient(to bottom, #2A1417, #1A0B0D);
                -fx-text-fill: #F5A396;
            }
            .button.danger:hover {
                -fx-background-color:
                        #0C0607,
                        linear-gradient(to bottom, #E8553D, rgba(232, 85, 61, 0.40)),
                        linear-gradient(to bottom, #3C1A1E, #240E11);
                -fx-text-fill: #FFFFFF;
            }
            .button.ghost {
                -fx-background-color: transparent;
                -fx-background-insets: 0;
                -fx-border-color: transparent;
                -fx-text-fill: %13$s;
                -fx-font-weight: normal;
                -fx-padding: 8px 12px;
                -fx-effect: null;
            }
            .button.ghost:hover {
                -fx-background-color: rgba(255, 255, 255, 0.06);
                -fx-background-insets: 0;
                -fx-background-radius: 3px;
                -fx-text-fill: %8$s;
            }
            .button.ghost:focused {
                -fx-background-color: rgba(231, 217, 107, 0.08);
                -fx-border-color: rgba(231, 217, 107, 0.55);
                -fx-border-width: 1px;
                -fx-border-radius: 3px;
            }
            .menu-button {
                -fx-min-width: 280px;
                -fx-font-size: 15.5px;
                -fx-font-weight: bold;
                -fx-padding: 12px 24px;
                -fx-background-insets: 0, 1, 2;
                -fx-background-radius: 3px, 2px, 2px;
            }

            /* ---- choice cards: one of a set, picked like a radio button ---- */
            .toggle-button {
                -fx-background-color: %10$s;
                -fx-text-fill: %8$s;
                -fx-border-color: %12$s;
                -fx-border-width: 1px;
                -fx-background-radius: 10px;
                -fx-border-radius: 10px;
                -fx-padding: 10px;
                -fx-cursor: hand;
            }
            .toggle-button:hover {
                -fx-background-color: %11$s;
                -fx-border-color: %4$s;
            }
            .toggle-button:selected {
                -fx-background-color: #2A2433;
                -fx-border-color: %7$s;
                -fx-border-width: 2px;
            }
            .toggle-button:focused {
                -fx-border-color: %8$s;
                -fx-border-width: 2px;
            }
            .toggle-button:selected:focused {
                -fx-border-color: %7$s;
                -fx-border-width: 3px;
            }

            /* ---- inputs ---- */
            .text-field, .password-field, .combo-box {
                -fx-background-color: %10$s;
                -fx-text-fill: %8$s;
                -fx-prompt-text-fill: %14$s;
                -fx-border-color: %12$s;
                -fx-background-radius: 8px;
                -fx-border-radius: 8px;
                -fx-padding: 7px 10px;
            }
            .combo-box {
                -fx-padding: 1px 2px;
            }
            .text-field:hover, .password-field:hover, .combo-box:hover {
                -fx-border-color: %4$s;
            }
            .text-field:focused, .password-field:focused, .combo-box:focused {
                -fx-border-color: %7$s;
                -fx-border-width: 2px;
            }
            .combo-box .list-cell {
                -fx-text-fill: %8$s;
                -fx-background-color: transparent;
            }
            .combo-box .arrow {
                -fx-background-color: %13$s;
            }
            .combo-box-popup .list-view {
                -fx-background-color: %10$s;
                -fx-border-color: %12$s;
            }
            .combo-box-popup .list-cell {
                -fx-background-color: %10$s;
                -fx-text-fill: %8$s;
                -fx-padding: 6px 10px;
            }
            .combo-box-popup .list-cell:hover, .combo-box-popup .list-cell:selected {
                -fx-background-color: %11$s;
            }
            .check-box {
                -fx-text-fill: %8$s;
                -fx-label-padding: 0 0 0 10px;
            }
            .check-box .box {
                -fx-background-color: %10$s;
                -fx-border-color: %4$s;
                -fx-border-radius: 5px;
                -fx-background-radius: 5px;
                -fx-padding: 3px;
            }
            .check-box:hover .box {
                -fx-border-color: %13$s;
            }
            .check-box:selected .box {
                -fx-background-color: %7$s;
                -fx-border-color: %7$s;
            }
            .check-box:selected .mark {
                -fx-background-color: #1A1408;
            }
            .check-box:focused .box {
                -fx-border-color: %7$s;
                -fx-border-width: 2px;
            }
            .slider .track {
                -fx-background-color: %11$s;
                -fx-background-radius: 4px;
                -fx-pref-height: 6px;
            }
            .slider .thumb {
                -fx-background-color: %7$s;
                -fx-background-radius: 999px;
                -fx-padding: 8px;
            }
            .slider:focused .thumb {
                -fx-effect: dropshadow(gaussian, rgba(231, 217, 107, 0.6), 8, 0.3, 0, 0);
            }
            .progress-bar > .track {
                -fx-background-color: %10$s;
                -fx-background-radius: 6px;
                -fx-border-color: %12$s;
                -fx-border-radius: 6px;
            }
            .progress-bar > .bar {
                -fx-background-radius: 5px;
                -fx-background-insets: 2px;
                -fx-padding: 4px;
            }
            .progress-indicator > .determinate > .indicator {
                -fx-background-color: %5$s;
            }
            .progress-indicator {
                -fx-progress-color: %5$s;
            }

            /* ---- lists and tables ---- */
            .table-view, .list-view {
                -fx-background-color: %9$s;
                -fx-control-inner-background: %9$s;
                -fx-control-inner-background-alt: #181320;
                -fx-table-cell-border-color: transparent;
                -fx-selection-bar: %11$s;
                -fx-selection-bar-non-focused: %10$s;
                -fx-border-color: %12$s;
                -fx-background-radius: 10px;
                -fx-border-radius: 10px;
                -fx-padding: 4px;
            }
            .list-view:focused, .table-view:focused {
                -fx-border-color: %4$s;
            }
            .list-cell, .table-row-cell {
                -fx-text-fill: %8$s;
                -fx-padding: 8px 12px;
                -fx-background-radius: 6px;
            }
            .table-row-cell {
                -fx-padding: 2px 0;
                -fx-cell-size: 38px;
            }
            .list-cell:hover, .table-row-cell:hover {
                -fx-background-color: %10$s;
            }
            .list-cell:selected, .table-row-cell:selected {
                -fx-background-color: %11$s;
                -fx-border-color: transparent transparent transparent %7$s;
                -fx-border-width: 0 0 0 3px;
            }
            .table-cell {
                -fx-text-fill: %8$s;
                -fx-alignment: center-left;
                -fx-padding: 0 12px;
            }
            .table-view .column-header-background, .table-view .column-header, .table-view .filler {
                -fx-background-color: transparent;
                -fx-border-color: transparent;
            }
            .table-view .column-header-background {
                -fx-border-color: transparent transparent %12$s transparent;
            }
            .table-view .column-header .label {
                -fx-text-fill: %14$s;
                -fx-font-size: 12px;
                -fx-font-weight: bold;
                -fx-alignment: center-left;
                -fx-padding: 6px 12px;
            }
            .table-view .placeholder .label, .list-view .placeholder .label {
                -fx-text-fill: %14$s;
            }

            /* ---- tabs: an underline, not boxes ---- */
            .tab-pane > .tab-header-area {
                -fx-padding: 0 0 6px 0;
            }
            .tab-pane > .tab-header-area > .tab-header-background {
                -fx-background-color: transparent;
                -fx-border-color: transparent transparent %12$s transparent;
            }
            .tab-pane .tab {
                -fx-background-color: transparent;
                -fx-padding: 6px 16px;
                -fx-border-color: transparent;
                -fx-border-width: 0 0 3px 0;
            }
            .tab-pane .tab:selected {
                -fx-border-color: transparent transparent %7$s transparent;
            }
            .tab-pane .tab .tab-label {
                -fx-text-fill: %14$s;
                -fx-font-size: 15px;
            }
            .tab-pane .tab:selected .tab-label, .tab-pane .tab:hover .tab-label {
                -fx-text-fill: %8$s;
            }
            .tab-pane .tab:selected .focus-indicator {
                -fx-border-color: transparent;
            }
            .tab-pane:focused > .tab-header-area > .headers-region > .tab:selected .focus-indicator {
                -fx-border-color: %7$s;
                -fx-border-width: 1px;
                -fx-border-radius: 4px;
            }

            /* ---- scroll bars: thin and dark ---- */
            .scroll-pane, .scroll-pane > .viewport {
                -fx-background-color: transparent;
            }
            .scroll-bar {
                -fx-background-color: transparent;
            }
            .scroll-bar:vertical {
                -fx-pref-width: 10px;
            }
            .scroll-bar:horizontal {
                -fx-pref-height: 10px;
            }
            .scroll-bar .track, .scroll-bar .track-background {
                -fx-background-color: transparent;
            }
            .scroll-bar .thumb {
                -fx-background-color: %4$s;
                -fx-background-radius: 999px;
                -fx-background-insets: 2px;
            }
            .scroll-bar .thumb:hover {
                -fx-background-color: %13$s;
            }
            .scroll-bar .increment-button, .scroll-bar .decrement-button {
                -fx-padding: 0;
                -fx-background-color: transparent;
            }
            .scroll-bar .increment-arrow, .scroll-bar .decrement-arrow {
                -fx-shape: " ";
                -fx-padding: 0;
            }
            .corner {
                -fx-background-color: transparent;
            }

            /* ---- dialogs and tooltips ---- */
            .dialog-pane {
                -fx-background-color: %9$s;
                -fx-border-color: %12$s;
            }
            .dialog-pane .label, .dialog-pane .content {
                -fx-text-fill: %8$s;
            }
            .dialog-pane > .button-bar > .container {
                -fx-padding: 6px 0 0 0;
            }
            .tooltip {
                -fx-background-color: %10$s;
                -fx-text-fill: %8$s;
                -fx-border-color: %12$s;
                -fx-background-radius: 6px;
                -fx-border-radius: 6px;
                -fx-font-size: 13px;
            }
            """.formatted(VOID, FLOOR, WALL, WALL_TOP, SHIMMER, DANGER, PARASITE, TEXT,
            SURFACE, SURFACE_RAISED, SURFACE_HOVER, BORDER, TEXT_DIM, TEXT_MUTED);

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
            .label, .check-box, .tab .tab-label, .dim, .hint, .chip {
                -fx-text-fill: #FFFFFF;
            }
            .title, .subtitle, .eyebrow, .screen-title {
                -fx-text-fill: #FFFF00;
            }
            .card, .chip, .list-view, .table-view {
                -fx-background-color: #000000;
                -fx-border-color: #FFFFFF;
            }
            .button, .button.ghost, .button.danger, .menu-button {
                -fx-background-color: #000000;
                -fx-text-fill: #FFFFFF;
                -fx-border-color: #FFFFFF;
                -fx-border-width: 2px;
            }
            .button.primary {
                -fx-background-color: #FFFF00;
                -fx-text-fill: #000000;
                -fx-border-color: #FFFF00;
            }
            .toggle-button {
                -fx-background-color: #000000;
                -fx-border-color: #FFFFFF;
                -fx-border-width: 2px;
            }
            .toggle-button:selected {
                -fx-border-color: #FFFF00;
                -fx-border-width: 4px;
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
