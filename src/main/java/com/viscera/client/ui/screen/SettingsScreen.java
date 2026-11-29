package com.viscera.client.ui.screen;

import com.viscera.client.ui.Theme;
import com.viscera.client.ui.component.Page;
import com.viscera.client.ui.input.GameAction;
import com.viscera.client.ui.input.KeyBindingConfig;
import com.viscera.client.ui.state.ClientSettings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Volume, accessibility and key binding settings, plus export and import of
 * a settings file. Changes apply straight away.
 */
public final class SettingsScreen implements Screen {

    private final ClientSettings settings;
    private final VBox content = new VBox(16);
    private final Page root;
    private final Slider master = new Slider(0, 100, 80);
    private final Slider music = new Slider(0, 100, 80);
    private final Label musicValue = new Label();
    private final Slider effects = new Slider(0, 100, 80);
    private final Label masterValue = new Label();
    private final Label effectsValue = new Label();
    private final CheckBox reducedMotion = new CheckBox("Reduced motion");
    private final CheckBox highContrast = new CheckBox("High contrast");
    private final CheckBox isometric = new CheckBox("Isometric map");
    private final CheckBox tutorialTips = new CheckBox("In-game guide");
    private final ComboBox<String> soundtrack = new ComboBox<>();
    private final ComboBox<String> buttonTheme = new ComboBox<>();
    private final Map<GameAction, Label> primaryCaps = new EnumMap<>(GameAction.class);
    private final Map<GameAction, Label> secondaryCaps = new EnumMap<>(GameAction.class);
    private final Label controlsPrompt = Page.hint("Click Change or Second key, then press any key.");
    private final Label status = new Label();
    private GameAction listeningFor;
    private int listeningSlot;

    /**
     * Creates the screen for the shared settings.
     *
     * @param screens manager used to navigate
     */
    public SettingsScreen(ScreenManager screens) {
        this.settings = ClientSettings.shared();

        root = new Page("Options", "Settings", "Changes apply straight away and are kept for next time.",
                screens::back);

        music.setAccessibleText("Music volume");
        music.valueProperty().addListener((o, a, v) -> {
            settings.setMusicVolume(v.doubleValue() / 100);
            musicValue.setText(percent(v.doubleValue()));
        });
        master.setAccessibleText("Master volume");
        effects.setAccessibleText("Effects volume");
        master.valueProperty().addListener((o, a, v) -> {
            settings.setMasterVolume(v.doubleValue() / 100);
            masterValue.setText(percent(v.doubleValue()));
        });
        effects.valueProperty().addListener((o, a, v) -> {
            settings.setSfxVolume(v.doubleValue() / 100);
            effectsValue.setText(percent(v.doubleValue()));
        });
        masterValue.setStyle("-fx-font-weight: bold; -fx-text-fill: " + Theme.SHIMMER + ";");
        masterValue.setAlignment(Pos.CENTER_RIGHT);
        masterValue.setMinWidth(44);
        effectsValue.setStyle("-fx-font-weight: bold; -fx-text-fill: " + Theme.SHIMMER + ";");
        effectsValue.setAlignment(Pos.CENTER_RIGHT);
        effectsValue.setMinWidth(44);

        GridPane audio = new GridPane();
        audio.setHgap(14);
        audio.setVgap(14);
        audio.getColumnConstraints().addAll(new ColumnConstraints(104), grow(), new ColumnConstraints(48));
        audio.setMaxWidth(Double.MAX_VALUE);
        master.setMaxWidth(Double.MAX_VALUE);
        effects.setMaxWidth(Double.MAX_VALUE);
        // a short sound when a slider is let go, so the new level can be heard
        master.setOnMouseReleased(e -> com.viscera.client.ui.audio.SoundEffects.play(
                com.viscera.client.ui.audio.SoundEffects.Sound.HIT));
        effects.setOnMouseReleased(e -> com.viscera.client.ui.audio.SoundEffects.play(
                com.viscera.client.ui.audio.SoundEffects.Sound.HIT));
        soundtrack.setId("music-track-choice");
        soundtrack.setAccessibleText("Background music");
        soundtrack.getItems().setAll(ClientSettings.MUSIC_TRACKS);
        soundtrack.setMaxWidth(Double.MAX_VALUE);
        soundtrack.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(String value) {
                if (value == null) return "Automatic";
                return switch (value) {
                    case "bgm_main_menu" -> "Main Menu";
                    case "bgm_shallow_caverns" -> "Shallow Caverns";
                    case "bgm_industrial_guts" -> "Industrial Guts";
                    case "bgm_deep_sanctum" -> "Deep Sanctum";
                    case "bgm_warden_encounter" -> "Warden Encounter";
                    case "bgm_summary_ambient" -> "Summary Ambient";
                    default -> "Automatic (follow the game)";
                };
            }
            @Override public String fromString(String value) { return value; }
        });
        soundtrack.valueProperty().addListener((o, old, choice) -> {
            settings.setMusicTrack(choice);
            ClientSettings.saveShared();
        });
        audio.addRow(3, dim("Soundtrack"), soundtrack);
        GridPane.setColumnSpan(soundtrack, 2);
        audio.addRow(0, dim("Master volume"), master, masterValue);
        audio.addRow(2, dim("Music volume"), music, musicValue);
        audio.addRow(1, dim("Effects volume"), effects, effectsValue);

        reducedMotion.setOnAction(e -> settings.setReducedMotion(reducedMotion.isSelected()));
        isometric.setOnAction(e -> settings.setIsometricView(isometric.isSelected()));
        tutorialTips.setOnAction(e -> settings.setShowTutorialTips(tutorialTips.isSelected()));
        buttonTheme.getItems().addAll(ClientSettings.BUTTON_THEMES);
        buttonTheme.setOnAction(e -> {
            String chosen = buttonTheme.getValue();
            if (chosen != null) {
                settings.setButtonTheme(chosen);
                ClientSettings.saveShared();
                if (root.getScene() != null) {
                    Theme.applyButtonTheme(root.getScene(), chosen);
                }
            }
        });
        highContrast.setOnAction(e -> {
            settings.setHighContrast(highContrast.isSelected());
            if (root.getScene() != null) {
                Theme.applyHighContrast(root.getScene(), highContrast.isSelected());
            }
        });

        VBox controlsList = new VBox(3);
        GameAction[] actions = GameAction.values();
        for (int i = 0; i < actions.length; i++) {
            GameAction action = actions[i];
            Label actionName = new Label(action.label());
            actionName.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
            actionName.setMinWidth(140);

            Label primary = new Label();
            primary.getStyleClass().add(Theme.KEYCAP_CLASS);
            primary.setMinWidth(74);
            primary.setAlignment(Pos.CENTER);
            primaryCaps.put(action, primary);

            Label secondary = new Label();
            secondary.getStyleClass().add(Theme.CHIP_CLASS);
            secondary.setMinWidth(74);
            secondary.setAlignment(Pos.CENTER);
            secondaryCaps.put(action, secondary);

            HBox keyGroup = new HBox(8, primary, secondary);
            keyGroup.setAlignment(Pos.CENTER_LEFT);
            Region rowGap = new Region();
            HBox.setHgrow(rowGap, Priority.ALWAYS);

            Button change = new Button("Change");
            change.setStyle("-fx-padding: 4px 12px; -fx-font-size: 12.5px;");
            change.setAccessibleText("Change key for " + action.label());
            change.setOnAction(e -> listen(action, 0));

            Button second = new Button("Second key");
            second.getStyleClass().add(Theme.GHOST_CLASS);
            second.setStyle("-fx-padding: 4px 9px; -fx-font-size: 12.5px;");
            second.setAccessibleText("Change second key for " + action.label());
            second.setOnAction(e -> listen(action, 1));

            HBox row = new HBox(10, actionName, keyGroup, rowGap, change, second);
            row.setAlignment(Pos.CENTER_LEFT);
            row.setPadding(new Insets(5, 10, 5, 10));
            String rowBg = i % 2 == 0 ? "rgba(255, 255, 255, 0.025)" : "transparent";
            row.setStyle("-fx-background-color: " + rowBg + "; -fx-background-radius: 3px;");
            controlsList.getChildren().add(row);
        }

        Button reset = new Button("Reset to defaults");
        reset.setOnAction(e -> {
            settings.resetToDefaults();
            refresh();
            say("Settings reset to defaults.");
        });
        Button export = new Button("Export...");
        export.setOnAction(e -> exportFile());
        Button importButton = new Button("Import...");
        importButton.setOnAction(e -> importFile());

        VBox sound = Page.card(10, Page.section("Audio"), Page.rule(), audio,
                Page.hint("Release a slider to preview volume level."));
        HBox themeRow = new HBox(10, dim("Button theme"), buttonTheme);
        themeRow.setAlignment(Pos.CENTER_LEFT);
        VBox displayAccess = Page.card(10, Page.section("Display & Accessibility"), Page.rule(),
                toggle(isometric, "Top-down is the default. Applies from the next run."),
                toggle(tutorialTips, "Show contextual tips while you play."),
                themeRow,
                Page.rule(),
                toggle(reducedMotion, "No shimmer pulse, sliding, shaking, flashes or bursts."),
                toggle(highContrast, "White and yellow outlines on black."));

        VBox leftColumn = new VBox(14, sound, displayAccess);
        leftColumn.setPrefWidth(390);
        leftColumn.setMinWidth(350);
        leftColumn.setMaxWidth(410);

        Region controlsGap = new Region();
        HBox.setHgrow(controlsGap, Priority.ALWAYS);
        HBox controlsHeader = new HBox(12, Page.section("Controls"), controlsGap, controlsPrompt);
        controlsHeader.setAlignment(Pos.CENTER_LEFT);

        VBox keysCard = Page.card(10, controlsHeader, Page.rule(), controlsList,
                Page.hint("Esc (pause and back) and Tab (move between buttons) can't be changed."));
        HBox.setHgrow(keysCard, Priority.ALWAYS);
        keysCard.setMaxWidth(Double.MAX_VALUE);

        HBox split = new HBox(16, leftColumn, keysCard);
        split.setAlignment(Pos.TOP_LEFT);

        status.setWrapText(true);
        status.getStyleClass().add(Theme.DIM_CLASS);
        content.getChildren().add(split);
        content.setPadding(new Insets(0, 4, 4, 0));
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        root.body(scroll).footer(reset, export, importButton, status);
        root.addEventFilter(KeyEvent.KEY_PRESSED, this::onKey);
        refresh();
    }

    private static ColumnConstraints grow() {
        ColumnConstraints c = new ColumnConstraints();
        c.setHgrow(Priority.ALWAYS);
        return c;
    }

    private static Label dim(String text) {
        Label l = new Label(text);
        l.getStyleClass().add(Theme.DIM_CLASS);
        return l;
    }

    /** A setting that is on or off, with a line saying what it does. */
    private static VBox toggle(CheckBox box, String what) {
        Label line = Page.hint(what);
        line.setPadding(new Insets(0, 0, 0, 30));
        box.setAccessibleHelp(what);
        return new VBox(4, box, line);
    }

    // -------------------------------------------------------------- rebinding

    private void listen(GameAction action, int slot) {
        listeningFor = action;
        listeningSlot = slot;
        refreshKeycaps();
        Label target = (slot == 0 ? primaryCaps : secondaryCaps).get(action);
        if (target != null) {
            target.setText("...");
            target.setOpacity(1.0);
            target.setStyle("-fx-border-color: " + Theme.PARASITE + "; -fx-border-width: 1.5px;"
                    + " -fx-border-radius: 3px; -fx-text-fill: " + Theme.PARASITE + ";");
        }
        String prompt = "Press a key for " + action.label() + (slot == 1 ? " (second key)" : "") + ". Esc cancels.";
        controlsPrompt.setText(prompt);
        controlsPrompt.setStyle("-fx-text-fill: " + Theme.PARASITE + "; -fx-font-weight: bold;");
        say(prompt);
    }

    private void onKey(KeyEvent event) {
        if (listeningFor == null) {
            return;
        }
        event.consume();
        GameAction action = listeningFor;
        listeningFor = null;
        resetPrompt();
        KeyCode key = event.getCode();
        if (key == KeyCode.ESCAPE) {
            refreshKeycaps();
            say("Key change cancelled.");
            return;
        }
        if (KeyBindingConfig.RESERVED.contains(key)) {
            refreshKeycaps();
            say("⚠ " + key.getName() + " can't be used. Pick another key.");
            return;
        }
        Optional<GameAction> moved = settings.keys().rebind(action, listeningSlot, key);
        refresh();
        say(action.label() + " is now " + settings.keys().describe(action) + "."
                + moved.map(other -> " " + other.label() + " got the old key.").orElse(""));
    }

    private void resetPrompt() {
        controlsPrompt.setText("Click Change or Second key, then press any key.");
        controlsPrompt.setStyle("");
    }

    // -------------------------------------------------------------- files

    private void exportFile() {
        FileChooser chooser = chooser("Export settings");
        chooser.setInitialFileName("viscera-settings.properties");
        File file = chooser.showSaveDialog(window());
        if (file == null) {
            return;
        }
        try (Writer out = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
            settings.export(out);
            say("Settings saved to " + file.getName() + ".");
        } catch (IOException ex) {
            say("⚠ Couldn't save the file. Check the folder and try again.");
        }
    }

    private void importFile() {
        File file = chooser("Import settings").showOpenDialog(window());
        if (file == null) {
            return;
        }
        try (Reader in = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            ClientSettings.ImportResult result = ClientSettings.importFrom(in);
            settings.copyFrom(result.settings());
            refresh();
            if (root.getScene() != null) {
                Theme.applyHighContrast(root.getScene(), settings.highContrast());
            }
            say(result.warnings().isEmpty() ? "Settings loaded from " + file.getName() + "."
                    : "⚠ Loaded with problems: " + String.join(" ", result.warnings()));
        } catch (IOException | IllegalArgumentException ex) {
            say("⚠ Couldn't read that file. Is it a Viscera settings file?");
        }
    }

    private static FileChooser chooser(String title) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Settings files", "*.properties"));
        return chooser;
    }

    private javafx.stage.Window window() {
        return root.getScene() == null ? null : root.getScene().getWindow();
    }

    // -------------------------------------------------------------- view

    private void refresh() {
        music.setValue(settings.musicVolume() * 100);
        master.setValue(settings.masterVolume() * 100);
        effects.setValue(settings.sfxVolume() * 100);
        masterValue.setText(percent(master.getValue()));
        effectsValue.setText(percent(effects.getValue()));
        reducedMotion.setSelected(settings.reducedMotion());
        highContrast.setSelected(settings.highContrast());
        isometric.setSelected(settings.isometricView());
        tutorialTips.setSelected(settings.showTutorialTips());
        soundtrack.setValue(settings.musicTrack());
        buttonTheme.setValue(settings.buttonTheme());
        if (root.getScene() != null) {
            Theme.applyButtonTheme(root.getScene(), settings.buttonTheme());
        }
        refreshKeycaps();
    }

    private void refreshKeycaps() {
        for (GameAction action : GameAction.values()) {
            List<KeyCode> keys = settings.keys().keysFor(action);
            Label p = primaryCaps.get(action);
            if (p != null) {
                p.setStyle("");
                p.setText(keys.isEmpty() ? "—" : keys.get(0).getName());
                p.setOpacity(keys.isEmpty() ? 0.45 : 1.0);
            }
            Label s = secondaryCaps.get(action);
            if (s != null) {
                s.setStyle("");
                boolean hasSecond = keys.size() > 1;
                s.setText(hasSecond ? keys.get(1).getName() : "—");
                s.setOpacity(hasSecond ? 1.0 : 0.40);
            }
        }
    }

    private void say(String text) {
        status.setText(text);
        status.setAccessibleText(text);
    }

    private static String percent(double value) {
        return Math.round(value) + "%";
    }

    @Override
    public Parent root() {
        return root;
    }

    @Override
    public String title() {
        return "Viscera | Settings";
    }

    @Override
    public void onShow() {
        refresh();
        isometric.requestFocus();
    }

    @Override
    public void onHide() {
        listeningFor = null;
        resetPrompt();
    }
}
