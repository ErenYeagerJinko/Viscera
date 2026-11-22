package com.viscera.client.ui.screen;

import com.viscera.client.ui.Theme;
import com.viscera.client.ui.input.GameAction;
import com.viscera.client.ui.input.KeyBindingConfig;
import com.viscera.client.ui.state.ClientSettings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * Volume, accessibility and key binding settings, plus export and import of
 * a settings file. Changes apply straight away.
 */
public final class SettingsScreen implements Screen {

    private final ClientSettings settings;
    private final VBox content = new VBox(16);
    private final ScrollPane root = new ScrollPane(content);
    private final Slider master = new Slider(0, 100, 80);
    private final Slider effects = new Slider(0, 100, 80);
    private final Label masterValue = new Label();
    private final Label effectsValue = new Label();
    private final CheckBox reducedMotion = new CheckBox("Reduced motion (no shimmer pulse, sliding, shaking or flashes)");
    private final CheckBox highContrast = new CheckBox("High contrast (white and yellow outlines on black)");
    private final CheckBox isometric = new CheckBox("Isometric map (top-down is the default; applies to the next run)");
    private final Map<GameAction, Label> keyLabels = new EnumMap<>(GameAction.class);
    private final Label status = new Label();
    private final Button back = new Button("Back");
    private GameAction listeningFor;
    private int listeningSlot;

    /**
     * Creates the screen for the shared settings.
     *
     * @param screens manager used to navigate
     */
    public SettingsScreen(ScreenManager screens) {
        this.settings = ClientSettings.shared();

        Label heading = new Label("Settings");
        heading.getStyleClass().add(Theme.SUBTITLE_CLASS);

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
        GridPane audio = new GridPane();
        audio.setHgap(12);
        audio.setVgap(8);
        audio.addRow(0, new Label("Master volume"), master, masterValue);
        audio.addRow(1, new Label("Effects volume"), effects, effectsValue);

        reducedMotion.setOnAction(e -> settings.setReducedMotion(reducedMotion.isSelected()));
        isometric.setOnAction(e -> settings.setIsometricView(isometric.isSelected()));
        highContrast.setOnAction(e -> {
            settings.setHighContrast(highContrast.isSelected());
            if (root.getScene() != null) {
                Theme.applyHighContrast(root.getScene(), highContrast.isSelected());
            }
        });

        GridPane controls = new GridPane();
        controls.setHgap(12);
        controls.setVgap(6);
        int row = 0;
        for (GameAction action : GameAction.values()) {
            Label keys = new Label();
            keys.setMinWidth(140);
            keyLabels.put(action, keys);
            Button change = new Button("Change");
            change.setAccessibleText("Change key for " + action.label());
            change.setOnAction(e -> listen(action, 0));
            Button second = new Button("Second key");
            second.setAccessibleText("Change second key for " + action.label());
            second.setOnAction(e -> listen(action, 1));
            controls.addRow(row++, new Label(action.label()), keys, change, second);
        }
        Label fixedKeys = new Label("Esc (pause/back) and Tab (move between buttons) can't be changed.");
        fixedKeys.getStyleClass().add(Theme.HINT_CLASS);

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
        back.setOnAction(e -> screens.back());
        HBox actions = new HBox(10, reset, export, importButton, back);

        status.setWrapText(true);
        content.setPadding(new Insets(32));
        content.setMaxWidth(820);
        content.getChildren().addAll(heading,
                section("Audio"), audio,
                section("Display"), isometric,
                section("Accessibility"), reducedMotion, highContrast,
                section("Controls"), controls, fixedKeys,
                actions, status);
        root.setFitToWidth(true);
        root.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        root.addEventFilter(KeyEvent.KEY_PRESSED, this::onKey);
        refresh();
    }

    // -------------------------------------------------------------- rebinding

    private void listen(GameAction action, int slot) {
        listeningFor = action;
        listeningSlot = slot;
        say("Press a key for " + action.label() + (slot == 1 ? " (second key)" : "") + ". Esc cancels.");
    }

    private void onKey(KeyEvent event) {
        if (listeningFor == null) {
            return;
        }
        event.consume();
        GameAction action = listeningFor;
        listeningFor = null;
        KeyCode key = event.getCode();
        if (key == KeyCode.ESCAPE) {
            say("Key change cancelled.");
            return;
        }
        if (KeyBindingConfig.RESERVED.contains(key)) {
            say("⚠ " + key.getName() + " can't be used. Pick another key.");
            return;
        }
        Optional<GameAction> moved = settings.keys().rebind(action, listeningSlot, key);
        refresh();
        say(action.label() + " is now " + settings.keys().describe(action) + "."
                + moved.map(other -> " " + other.label() + " got the old key.").orElse(""));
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
        master.setValue(settings.masterVolume() * 100);
        effects.setValue(settings.sfxVolume() * 100);
        masterValue.setText(percent(master.getValue()));
        effectsValue.setText(percent(effects.getValue()));
        reducedMotion.setSelected(settings.reducedMotion());
        highContrast.setSelected(settings.highContrast());
        isometric.setSelected(settings.isometricView());
        keyLabels.forEach((action, label) -> label.setText(settings.keys().describe(action)));
    }

    private void say(String text) {
        status.setText(text);
        status.setAccessibleText(text);
    }

    private static Label section(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        VBox.setMargin(label, new Insets(8, 0, 0, 0));
        label.setAlignment(Pos.CENTER_LEFT);
        return label;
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
        back.requestFocus();
    }

    @Override
    public void onHide() {
        listeningFor = null;
    }
}
