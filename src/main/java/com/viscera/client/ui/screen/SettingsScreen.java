package com.viscera.client.ui.screen;

import com.viscera.client.ui.Theme;
import com.viscera.client.ui.component.Page;
import com.viscera.client.ui.input.GameAction;
import com.viscera.client.ui.input.KeyBindingConfig;
import com.viscera.client.ui.state.ClientSettings;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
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
    private final Slider effects = new Slider(0, 100, 80);
    private final Label masterValue = new Label();
    private final Label effectsValue = new Label();
    private final CheckBox reducedMotion = new CheckBox("Reduced motion");
    private final CheckBox highContrast = new CheckBox("High contrast");
    private final CheckBox isometric = new CheckBox("Isometric map");
    private final CheckBox tutorialTips = new CheckBox("In-game guide");
    private final Map<GameAction, Label> keyLabels = new EnumMap<>(GameAction.class);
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
        audio.setHgap(16);
        audio.setVgap(12);
        audio.getColumnConstraints().addAll(new ColumnConstraints(110), grow(), new ColumnConstraints(44));
        audio.setMaxWidth(Double.MAX_VALUE);
        master.setMaxWidth(Double.MAX_VALUE);
        effects.setMaxWidth(Double.MAX_VALUE);
        // a short sound when a slider is let go, so the new level can be heard
        master.setOnMouseReleased(e -> com.viscera.client.ui.audio.SoundEffects.play(
                com.viscera.client.ui.audio.SoundEffects.Sound.HIT));
        effects.setOnMouseReleased(e -> com.viscera.client.ui.audio.SoundEffects.play(
                com.viscera.client.ui.audio.SoundEffects.Sound.HIT));
        audio.addRow(0, dim("Master volume"), master, masterValue);
        audio.addRow(1, dim("Effects volume"), effects, effectsValue);

        reducedMotion.setOnAction(e -> settings.setReducedMotion(reducedMotion.isSelected()));
        isometric.setOnAction(e -> settings.setIsometricView(isometric.isSelected()));
        tutorialTips.setOnAction(e -> settings.setShowTutorialTips(tutorialTips.isSelected()));
        highContrast.setOnAction(e -> {
            settings.setHighContrast(highContrast.isSelected());
            if (root.getScene() != null) {
                Theme.applyHighContrast(root.getScene(), highContrast.isSelected());
            }
        });

        GridPane controls = new GridPane();
        controls.setHgap(12);
        controls.setVgap(6);
        // keys sit next to the buttons that change them
        controls.getColumnConstraints().addAll(new ColumnConstraints(170), new ColumnConstraints(170));
        int row = 0;
        for (GameAction action : GameAction.values()) {
            Label keys = new Label();
            keys.getStyleClass().add(Theme.CHIP_CLASS);
            keyLabels.put(action, keys);
            Button change = new Button("Change");
            change.setAccessibleText("Change key for " + action.label());
            change.setOnAction(e -> listen(action, 0));
            Button second = new Button("Second key");
            second.getStyleClass().add(Theme.GHOST_CLASS);
            second.setAccessibleText("Change second key for " + action.label());
            second.setOnAction(e -> listen(action, 1));
            controls.addRow(row++, new Label(action.label()), keys, change, second);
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

        VBox display = Page.card(14, Page.section("Display"),
                toggle(isometric, "Top-down is the default. Applies from the next run."),
                toggle(tutorialTips, "Show contextual tips while you play."));
        VBox access = Page.card(14, Page.section("Accessibility"),
                toggle(reducedMotion, "No shimmer pulse, sliding, shaking, flashes or bursts."),
                toggle(highContrast, "White and yellow outlines on black."));
        VBox sound = Page.card(14, Page.section("Audio"), audio);
        HBox top = new HBox(16, display, access, sound);
        for (javafx.scene.Node card : top.getChildren()) {
            HBox.setHgrow(card, Priority.ALWAYS);
            ((Region) card).setMaxWidth(Double.MAX_VALUE);
            ((Region) card).setPrefWidth(320);
        }
        VBox keysCard = Page.card(14, Page.section("Controls"), controls,
                Page.hint("Esc (pause and back) and Tab (move between buttons) can't be changed."));

        status.setWrapText(true);
        status.getStyleClass().add(Theme.DIM_CLASS);
        content.getChildren().addAll(top, keysCard);
        content.setPadding(new Insets(0, 14, 8, 0));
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
        tutorialTips.setSelected(settings.showTutorialTips());
        keyLabels.forEach((action, label) -> label.setText(settings.keys().describe(action)));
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
        root.backButton().requestFocus();
    }

    @Override
    public void onHide() {
        listeningFor = null;
    }
}
