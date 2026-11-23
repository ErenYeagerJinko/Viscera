package com.viscera.client.ui.screen;

import com.viscera.client.ui.Theme;
import com.viscera.client.ui.input.SeedParser;
import com.viscera.client.ui.state.ProfileStore;
import com.viscera.client.ui.state.ProfileStore.Profile;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Optional;

/**
 * Pick, create, rename or delete a profile, choose a seed and a starting
 * host, then play or resume. Uses the local profile store until the client
 * is connected to the server.
 */
public final class ProfileSelectScreen implements Screen {

    /** Hosts a run can start in; the GDD default is the Guard. */
    public static final List<String> HOSTS = List.of("Guard", "Bat", "Scout", "Medic");

    private final ScreenManager screens;
    private final ProfileStore store;
    private final VBox root = new VBox(14);
    private final ListView<Profile> list = new ListView<>();
    private final Label details = new Label();
    private final Label message = new Label();
    private final TextField seedField = new TextField();
    private final ComboBox<String> hostChoice = new ComboBox<>();
    private final Button rename = new Button("Rename");
    private final Button delete = new Button("Delete");
    private final Button play = new Button("Play");
    private final Button resume = new Button("Resume saved run");

    /**
     * Creates the screen using the shared local profile store.
     *
     * @param screens manager used to navigate
     */
    public ProfileSelectScreen(ScreenManager screens) {
        this(screens, ProfileStore.shared());
    }

    /**
     * Creates the screen with a given profile store.
     *
     * @param screens manager used to navigate
     * @param store   where profiles are kept
     */
    public ProfileSelectScreen(ScreenManager screens, ProfileStore store) {
        this.screens = screens;
        this.store = store;

        Label heading = new Label("Profiles");
        heading.getStyleClass().add(Theme.SUBTITLE_CLASS);

        list.setCellFactory(v -> new ListCell<>() {
            @Override
            protected void updateItem(Profile p, boolean empty) {
                super.updateItem(p, empty);
                setText(empty || p == null ? null
                        : p.name() + (p.hasSavedRun() ? "   (saved run)" : ""));
            }
        });
        list.setPrefHeight(220);
        list.setAccessibleText("Profiles");
        list.getSelectionModel().selectedItemProperty().addListener((obs, old, p) -> showDetails(p));

        Button create = new Button("New profile");
        create.setOnAction(e -> createProfile());
        rename.setOnAction(e -> renameSelected());
        delete.setOnAction(e -> deleteSelected());
        HBox manage = new HBox(10, create, rename, delete);

        seedField.setPromptText("e.g. 12345 or 0x5EED");
        seedField.setAccessibleText("Seed");
        seedField.setPrefColumnCount(18);
        seedField.textProperty().addListener((obs, old, text) -> message.setText(""));
        Button randomise = new Button("Randomise");
        randomise.setOnAction(e -> seedField.setText(SeedParser.format(SeedParser.random())));
        hostChoice.getItems().setAll(HOSTS);
        hostChoice.getSelectionModel().selectFirst();
        hostChoice.setAccessibleText("Starting host");
        HBox seedRow = new HBox(10, new Label("Seed"), seedField, randomise, new Label("Start as"), hostChoice);
        seedRow.setAlignment(Pos.CENTER_LEFT);

        play.setDefaultButton(true);
        play.setOnAction(e -> playSelected());
        resume.setOnAction(e -> resumeSelected());
        Button back = new Button("Back");
        back.setOnAction(e -> screens.back());
        HBox actions = new HBox(10, play, resume, back);

        message.setWrapText(true);
        message.getStyleClass().add(Theme.ERROR_CLASS);
        Label note = new Label("Profiles are kept locally for now and reset when the game closes. "
                + "Quick Play uses the same practice floor whatever seed or host you pick.");
        note.setWrapText(true);
        note.getStyleClass().add(Theme.HINT_CLASS);

        VBox.setVgrow(list, Priority.ALWAYS);
        root.setPadding(new Insets(32));
        root.setMaxWidth(760);
        root.getChildren().addAll(heading, list, details, manage, seedRow, actions, message, note);

        seedField.setText(SeedParser.format(SeedParser.random()));
        reload(null);
    }

    // -------------------------------------------------------------- actions

    private void createProfile() {
        prompt("New profile", "Name for the new profile:", "").ifPresent(name -> {
            ProfileStore.Result result = store.create(name);
            if (result.ok()) {
                reload(result.profile().id());
            } else {
                showError(result.error());
            }
        });
    }

    private void renameSelected() {
        selected().ifPresent(p -> prompt("Rename profile", "New name for " + p.name() + ":", p.name())
                .ifPresent(name -> {
                    ProfileStore.Result result = store.rename(p.id(), name);
                    if (result.ok()) {
                        reload(p.id());
                    } else {
                        showError(result.error());
                    }
                }));
    }

    private void deleteSelected() {
        selected().ifPresent(p -> {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Delete " + p.name() + " and all its runs? This can't be undone.",
                    ButtonType.CANCEL, ButtonType.OK);
            confirm.setTitle("Delete profile");
            confirm.setHeaderText(null);
            confirm.getDialogPane().getStylesheets().add(Theme.stylesheet());
            ((Button) confirm.getDialogPane().lookupButton(ButtonType.OK)).setText("Delete");
            ((Button) confirm.getDialogPane().lookupButton(ButtonType.CANCEL)).setDefaultButton(true);
            ((Button) confirm.getDialogPane().lookupButton(ButtonType.OK)).setDefaultButton(false);
            confirm.showAndWait().filter(b -> b == ButtonType.OK).ifPresent(b -> {
                store.delete(p.id());
                reload(null);
            });
        });
    }

    private void playSelected() {
        Optional<Profile> profile = selected();
        if (profile.isEmpty()) {
            showError("Pick or create a profile first.");
            return;
        }
        SeedParser.Result seed = SeedParser.parse(seedField.getText());
        if (!seed.valid()) {
            showError(seed.error());
            seedField.requestFocus();
            return;
        }
        screens.show(new GamePlayScreen(screens, profile.get().name() + "  ·  "
                + hostChoice.getValue() + "  ·  seed " + SeedParser.format(seed.seed()),
                profile.get().name(), seed.seed(), hostChoice.getValue()));
    }

    private void resumeSelected() {
        selected().filter(Profile::hasSavedRun).ifPresent(p -> {
            store.clearSavedRun(p.id());
            reload(p.id());
            screens.show(new GamePlayScreen(screens, p.name() + "  ·  resumed run", p.name(),
                    SeedParser.random()));
        });
    }

    // -------------------------------------------------------------- view

    private void reload(String selectId) {
        list.getItems().setAll(store.list());
        Optional<Profile> target = selectId == null ? Optional.empty()
                : list.getItems().stream().filter(p -> p.id().equals(selectId)).findFirst();
        if (target.isPresent()) {
            list.getSelectionModel().select(target.get());
        } else if (!list.getItems().isEmpty()) {
            list.getSelectionModel().selectFirst();
        } else {
            showDetails(null);
        }
    }

    private void showDetails(Profile p) {
        boolean none = p == null;
        rename.setDisable(none);
        delete.setDisable(none);
        play.setDisable(none);
        resume.setDisable(none || !p.hasSavedRun());
        details.setText(none ? "No profile selected. Create one to start."
                : p.name() + "  ·  runs played " + p.runsPlayed() + "  ·  best score " + p.bestScore());
    }

    private Optional<Profile> selected() {
        return Optional.ofNullable(list.getSelectionModel().getSelectedItem());
    }

    private Optional<String> prompt(String title, String text, String initial) {
        TextInputDialog dialog = new TextInputDialog(initial);
        dialog.setTitle(title);
        dialog.setHeaderText(null);
        dialog.setContentText(text);
        dialog.getDialogPane().getStylesheets().add(Theme.stylesheet());
        return dialog.showAndWait();
    }

    private void showError(String text) {
        message.setText("⚠ " + text);
    }

    @Override
    public Parent root() {
        return root;
    }

    @Override
    public String title() {
        return "Viscera | Profiles";
    }

    @Override
    public void onShow() {
        reload(selected().map(Profile::id).orElse(null));
        list.requestFocus();
    }
}
