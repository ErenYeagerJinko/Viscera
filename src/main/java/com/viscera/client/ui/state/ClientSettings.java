package com.viscera.client.ui.state;

import com.viscera.client.ui.input.KeyBindingConfig;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * The player's settings: volumes, accessibility options and key bindings.
 * One shared instance is used by every screen while the game runs, and it
 * can be exported to and imported from a {@code .properties} file.
 */
public final class ClientSettings {

    /** Default volume for music and effects, 0 to 1. */
    public static final double DEFAULT_VOLUME = 0.8;

    private static final String MASTER = "audio.master";
    private static final String MUSIC_TRACK = "audio.track";
    /** Available soundtrack choices; automatic follows the current screen and floor. */
    public static final List<String> MUSIC_TRACKS = List.of("automatic", "bgm_main_menu",
            "bgm_shallow_caverns", "bgm_industrial_guts", "bgm_deep_sanctum",
            "bgm_warden_encounter", "bgm_summary_ambient");
    private static final String SFX = "audio.effects";
    private static final String REDUCED_MOTION = "access.reducedMotion";
    private static final String HIGH_CONTRAST = "access.highContrast";
    private static final String ISOMETRIC = "view.isometric";
    private static final String TUTORIAL_TIPS = "view.tutorialTips";
    private static final String BUTTON_THEME = "ui.buttonTheme";
    private static final String MENU_BG = "ui.menuBackground";
    private static final String MENU_BG_LOCKED = "ui.menuBackgroundLocked";
    private static final String KEY_PREFIX = "key.";
    private static final ClientSettings SHARED = new ClientSettings();

    public static final List<String> BUTTON_THEMES = List.of(
            "default", "base", "amber", "crimson", "cyan", "magenta", "slate");
    public static final List<String> MENU_BACKGROUNDS = List.of(
            "main_menu_tree_purple.png",
            "main_menu_tree_purples.png",
            "main_menu_cave_purple.png",
            "main_menu_cave_teal.png",
            "run_summary_forest.png",
            "game_over_cave_monster.png",
            "game_over_kneeling.png"
    );

    private String musicTrack = "automatic";
    private double musicVolume = DEFAULT_VOLUME;
    private double masterVolume = DEFAULT_VOLUME;
    private double sfxVolume = DEFAULT_VOLUME;
    private boolean reducedMotion;
    private boolean highContrast;
    private boolean isometricView;
    private boolean showTutorialTips = true;
    private String buttonTheme = "default";
    private String menuBackground = "main_menu_tree_purple.png";
    private boolean menuBackgroundLocked;
    private final KeyBindingConfig keys = KeyBindingConfig.defaults();

    /**
     * Creates settings with the defaults.
     */
    public ClientSettings() {
        // defaults set above
    }

    /**
     * The settings shared by all screens.
     *
     * @return the shared settings
     */
    public static ClientSettings shared() {
        return SHARED;
    }

    private static java.nio.file.Path defaultFile() {
        return java.nio.file.Path.of(System.getProperty("user.home"), ".viscera", "settings.properties");
    }

    /** Loads persisted settings from {@code ~/.viscera/settings.properties} if present. */
    public static void loadShared() {
        java.nio.file.Path path = defaultFile();
        if (!java.nio.file.Files.isRegularFile(path)) {
            return;
        }
        try (Reader in = java.nio.file.Files.newBufferedReader(path, java.nio.charset.StandardCharsets.UTF_8)) {
            SHARED.copyFrom(importFrom(in).settings());
        } catch (IOException ignored) {
            // Keep defaults if settings file is unreadable
        }
    }

    /** Saves shared settings to {@code ~/.viscera/settings.properties}. */
    public static void saveShared() {
        java.nio.file.Path path = defaultFile();
        try {
            java.nio.file.Files.createDirectories(path.getParent());
            try (Writer out = java.nio.file.Files.newBufferedWriter(path, java.nio.charset.StandardCharsets.UTF_8)) {
                SHARED.export(out);
            }
        } catch (IOException ignored) {
            // Ignore write errors on read-only environments
        }
    }

    /** Returns the selected music track or automatic.
     * @return stable soundtrack choice
     */
    public String musicTrack() { return musicTrack; }

    /** Selects a soundtrack, falling back to automatic for unknown values.
     * @param track one of MUSIC_TRACKS, or null for automatic
     */
    public void setMusicTrack(String track) {
        musicTrack = track != null && MUSIC_TRACKS.contains(track) ? track : "automatic";
    }

    /**
     * Returns the music volume from zero to one.
     * @return music volume
     */
    public double musicVolume() { return musicVolume; }

    /**
     * Sets music volume.
     * @param volume value clamped to zero through one
     */
    public void setMusicVolume(double volume) { musicVolume = clamp(volume); }

    /**
     * Returns master volume.
     * @return volume from zero to one
     */
    public double masterVolume() {
        return masterVolume;
    }

    /**
     * Sets the master volume, clamped to 0 to 1.
     *
     * @param volume new volume
     */
    public void setMasterVolume(double volume) {
        masterVolume = clamp(volume);
    }

    /**
     * Effects volume.
     *
     * @return 0 to 1
     */
    public double sfxVolume() {
        return sfxVolume;
    }

    /**
     * Sets the effects volume, clamped to 0 to 1.
     *
     * @param volume new volume
     */
    public void setSfxVolume(double volume) {
        sfxVolume = clamp(volume);
    }

    /**
     * Whether animations are turned off: no shimmer pulse, tweens, shake or flashes.
     *
     * @return true when reduced motion is on
     */
    public boolean reducedMotion() {
        return reducedMotion;
    }

    /**
     * Turns reduced motion on or off.
     *
     * @param on true to reduce motion
     */
    public void setReducedMotion(boolean on) {
        reducedMotion = on;
    }

    /**
     * Whether the high-contrast look is used.
     *
     * @return true when high contrast is on
     */
    public boolean highContrast() {
        return highContrast;
    }

    /**
     * Turns high contrast on or off.
     *
     * @param on true for high contrast
     */
    public void setHighContrast(boolean on) {
        highContrast = on;
    }

    /**
     * Whether the map is drawn in the isometric view instead of top-down (the default).
     *
     * @return true for isometric
     */
    public boolean isometricView() {
        return isometricView;
    }

    /**
     * Chooses the map view. Takes effect the next time a run starts.
     *
     * @param on true for isometric, false for top-down
     */
    public void setIsometricView(boolean on) {
        isometricView = on;
    }

    /**
     * Whether progressive in-game tutorial tips are shown during runs.
     *
     * @return true when tips are enabled
     */
    public boolean showTutorialTips() {
        return showTutorialTips;
    }

    /**
     * Turns progressive in-game tutorial tips on or off.
     *
     * @param on true to show tips
     */
    public void setShowTutorialTips(boolean on) {
        showTutorialTips = on;
    }

    public String buttonTheme() {
        return buttonTheme;
    }

    public void setButtonTheme(String theme) {
        if (theme != null && BUTTON_THEMES.contains(theme)) {
            buttonTheme = theme;
        }
    }

    public String menuBackground() {
        return menuBackground;
    }

    public void setMenuBackground(String bg) {
        if (bg != null && MENU_BACKGROUNDS.contains(bg)) {
            menuBackground = bg;
        }
    }

    public boolean isMenuBackgroundLocked() {
        return menuBackgroundLocked;
    }

    public void setMenuBackgroundLocked(boolean locked) {
        menuBackgroundLocked = locked;
    }

    /**
     * The key bindings. Changes to the returned object take effect straight away.
     *
     * @return the bindings
     */
    public KeyBindingConfig keys() {
        return keys;
    }

    /**
     * Puts every setting back to its default.
     */
    public void resetToDefaults() {
        musicTrack = "automatic";
        musicVolume = DEFAULT_VOLUME;
        masterVolume = DEFAULT_VOLUME;
        sfxVolume = DEFAULT_VOLUME;
        reducedMotion = false;
        highContrast = false;
        isometricView = false;
        showTutorialTips = true;
        buttonTheme = "default";
        menuBackground = "main_menu_tree_purple.png";
        menuBackgroundLocked = false;
        keys.resetToDefaults();
    }

    /**
     * Copies every value from other settings into these, for example after an import.
     *
     * @param other settings to copy
     */
    public void copyFrom(ClientSettings other) {
        musicTrack = other.musicTrack;
        musicVolume = other.musicVolume;
        masterVolume = other.masterVolume;
        sfxVolume = other.sfxVolume;
        reducedMotion = other.reducedMotion;
        highContrast = other.highContrast;
        isometricView = other.isometricView;
        showTutorialTips = other.showTutorialTips;
        buttonTheme = other.buttonTheme;
        menuBackground = other.menuBackground;
        menuBackgroundLocked = other.menuBackgroundLocked;
        // copy into the existing object so the game's input mapper keeps working with it
        keys.copyFrom(other.keys);
    }

    /**
     * Writes the settings as a properties file.
     *
     * @param out where to write
     * @throws IOException if writing fails
     */
    public void export(Writer out) throws IOException {
        Properties p = new Properties();
        p.setProperty(MUSIC_TRACK, musicTrack);
        p.setProperty("audio.music", String.valueOf(musicVolume));
        p.setProperty(MASTER, String.valueOf(masterVolume));
        p.setProperty(SFX, String.valueOf(sfxVolume));
        p.setProperty(REDUCED_MOTION, String.valueOf(reducedMotion));
        p.setProperty(HIGH_CONTRAST, String.valueOf(highContrast));
        p.setProperty(ISOMETRIC, String.valueOf(isometricView));
        p.setProperty(TUTORIAL_TIPS, String.valueOf(showTutorialTips));
        p.setProperty(BUTTON_THEME, buttonTheme);
        p.setProperty(MENU_BG, menuBackground);
        p.setProperty(MENU_BG_LOCKED, String.valueOf(menuBackgroundLocked));
        keys.toMap().forEach((action, keyNames) -> p.setProperty(KEY_PREFIX + action, keyNames));
        p.store(out, "Viscera settings");
    }

    /**
     * Result of reading a settings file.
     *
     * @param settings the settings read; missing or bad values use the defaults
     * @param warnings one line per value that couldn't be used, empty if everything was fine
     */
    public record ImportResult(ClientSettings settings, List<String> warnings) {

        /**
         * Copies the warning list so the record stays immutable.
         *
         * @param settings the settings read
         * @param warnings problems found
         */
        public ImportResult {
            warnings = List.copyOf(warnings);
        }
    }

    /**
     * Reads settings written by {@link #export(Writer)}. Never fails on bad
     * values: each one is replaced by its default and reported as a warning.
     *
     * @param in where to read from
     * @return the settings and any warnings
     * @throws IOException if the file can't be read at all
     */
    public static ImportResult importFrom(Reader in) throws IOException {
        Properties p = new Properties();
        p.load(in);
        List<String> warnings = new ArrayList<>();
        ClientSettings s = new ClientSettings();
        s.setMusicTrack(p.getProperty(MUSIC_TRACK));
        if (p.containsKey(MUSIC_TRACK) && !MUSIC_TRACKS.contains(p.getProperty(MUSIC_TRACK)))
            warnings.add("Unknown music track; using Automatic.");
        s.musicVolume = readVolume(p, "audio.music", "Music volume", warnings);
        s.masterVolume = readVolume(p, MASTER, "Master volume", warnings);
        s.sfxVolume = readVolume(p, SFX, "Effects volume", warnings);
        s.reducedMotion = readFlag(p, REDUCED_MOTION, "Reduced motion", warnings, false);
        s.highContrast = readFlag(p, HIGH_CONTRAST, "High contrast", warnings, false);
        s.isometricView = readFlag(p, ISOMETRIC, "Isometric view", warnings, false);
        s.showTutorialTips = readFlag(p, TUTORIAL_TIPS, "In-game guide", warnings, true);
        s.setButtonTheme(p.getProperty(BUTTON_THEME));
        s.setMenuBackground(p.getProperty(MENU_BG));
        s.menuBackgroundLocked = readFlag(p, MENU_BG_LOCKED, "Menu background locked", warnings, false);
        Map<String, String> keyMap = new LinkedHashMap<>();
        for (String name : p.stringPropertyNames()) {
            if (name.startsWith(KEY_PREFIX)) {
                keyMap.put(name.substring(KEY_PREFIX.length()), p.getProperty(name));
            }
        }
        s.keys.copyFrom(KeyBindingConfig.fromMap(keyMap));
        // warn only about actions the file mentions whose keys didn't survive as written
        Map<String, String> loaded = s.keys.toMap();
        for (Map.Entry<String, String> entry : keyMap.entrySet()) {
            String written = entry.getValue().replace(" ", "").toUpperCase(java.util.Locale.ROOT);
            if (!written.equals(loaded.get(entry.getKey()))) {
                warnings.add("Some key bindings weren't valid, so their defaults are used.");
                break;
            }
        }
        return new ImportResult(s, warnings);
    }

    private static double readVolume(Properties p, String key, String label, List<String> warnings) {
        String raw = p.getProperty(key);
        if (raw == null) {
            return DEFAULT_VOLUME;
        }
        try {
            double v = Double.parseDouble(raw.trim());
            if (v < 0 || v > 1 || Double.isNaN(v)) {
                warnings.add(label + " must be between 0 and 1, so the default is used.");
                return DEFAULT_VOLUME;
            }
            return v;
        } catch (NumberFormatException e) {
            warnings.add(label + " isn't a number, so the default is used.");
            return DEFAULT_VOLUME;
        }
    }

    private static boolean readFlag(Properties p, String key, String label, List<String> warnings, boolean fallback) {
        String raw = p.getProperty(key);
        if (raw == null) {
            return fallback;
        }
        String v = raw.trim();
        if (!v.equalsIgnoreCase("true") && !v.equalsIgnoreCase("false")) {
            warnings.add(label + " should be true or false, so the default is used.");
            return fallback;
        }
        return Boolean.parseBoolean(v);
    }

    private static double clamp(double v) {
        return Double.isNaN(v) ? DEFAULT_VOLUME : Math.max(0, Math.min(1, v));
    }
}
