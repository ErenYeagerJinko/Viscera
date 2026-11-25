package com.viscera.client.ui.screen;

import com.viscera.client.ui.Theme;
import com.viscera.client.ui.component.Page;
import com.viscera.client.ui.input.SeedParser;
import com.viscera.client.ui.state.ProfileStore;
import com.viscera.client.api.ApiExceptionHandler;
import com.viscera.client.api.ServerConnection;
import com.viscera.client.ui.state.ProfileGateway;
import com.viscera.client.ui.state.ProfileStore.Profile;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Optional;

/**
 * Pick, create, rename or delete a profile, choose a seed and a starting
 * host, then play or resume. Uses the game server's profiles when it runs,
 * otherwise a local list that resets when the game closes.
 */
public final class ProfileSelectScreen implements Screen {

    /** Hosts a run can start in; the GDD default is the Guard. */
    public static final List<String> HOSTS = List.of("Guard", "Bat", "Scout", "Medic");

    private final ScreenManager screens;
    private final ProfileGateway gateway;
    private final Page root;
    private final ListView<Profile> list = new ListView<>();
    private final Label details = new Label();
    private final Label message = new Label();
    private final TextField seedField = new TextField();
    private final ToggleGroup hostGroup = new ToggleGroup();
    private String selectedHost = HOSTS.get(0);
    private final Button rename = new Button("Rename");
    private final Button delete = new Button("Delete");
    private final Button play = Page.primary("Play");
    private final Button resume = new Button("Resume saved run");

    /**
     * Creates the screen. Profiles come from the game server when it is
     * running, otherwise from the local store.
     *
     * @param screens manager used to navigate
     */
    public ProfileSelectScreen(ScreenManager screens) {
        this(screens, ServerConnection.client().map(ProfileGateway::server)
                .orElseGet(() -> ProfileGateway.local(ProfileStore.shared())));
    }

    /**
     * Creates the screen with a given source of profiles.
     *
     * @param screens manager used to navigate
     * @param gateway where profiles come from
     */
    public ProfileSelectScreen(ScreenManager screens, ProfileGateway gateway) {
        this.screens = screens;
        this.gateway = gateway;

        root = new Page("Play", "Profiles", "Pick who is playing, then set up the run.", screens::back);

        list.setCellFactory(v -> new ListCell<>() {
            @Override
            protected void updateItem(Profile p, boolean empty) {
                super.updateItem(p, empty);
                if (empty || p == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                Label name = new Label(p.name());
                name.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
                HBox line = new HBox(10, name);
                line.setAlignment(Pos.CENTER_LEFT);
                if (p.hasSavedRun()) {
                    Label saved = new Label("Saved run");
                    saved.getStyleClass().add(Theme.CHIP_CLASS);
                    line.getChildren().add(saved);
                }
                setText(null);
                setGraphic(line);
                setAccessibleText(p.name() + (p.hasSavedRun() ? ", has a saved run" : ""));
            }
        });
        Label empty = new Label("No profiles yet.\nCreate one to keep your scores.");
        empty.getStyleClass().add(Theme.DIM_CLASS);
        empty.setStyle("-fx-text-alignment: center;");
        list.setPlaceholder(empty);
        list.setAccessibleText("Profiles");
        list.getSelectionModel().selectedItemProperty().addListener((obs, old, p) -> showDetails(p));
        VBox.setVgrow(list, Priority.ALWAYS);

        Button create = new Button("+  New profile");
        create.setOnAction(e -> createProfile());
        rename.setOnAction(e -> renameSelected());
        delete.getStyleClass().add(Theme.DANGER_CLASS);
        delete.setOnAction(e -> deleteSelected());
        HBox manage = new HBox(8, create, rename, delete);
        // never shorten a button's label: thicker high-contrast outlines must not squeeze it to "Rena..."
        manage.getChildren().forEach(b -> ((Button) b).setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE));
        details.getStyleClass().add(Theme.DIM_CLASS);
        details.setWrapText(true);
        VBox profiles = Page.card(12, Page.section("Profiles"), list, details, manage);
        profiles.setPrefWidth(400);
        profiles.setMinWidth(360);

        // starting host: a card for each, with its portrait and what makes it different
        HBox hosts = new HBox(10);
        for (String host : HOSTS) {
            ToggleButton card = hostCard(host);
            hosts.getChildren().add(card);
            HBox.setHgrow(card, Priority.ALWAYS);
        }
        hostGroup.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null) {
                old.setSelected(true); // one host is always chosen
            } else {
                selectedHost = (String) now.getUserData();
            }
        });
        ((ToggleButton) hosts.getChildren().get(0)).setSelected(true);

        seedField.setPromptText("e.g. 12345 or 0x5EED");
        seedField.setAccessibleText("Seed");
        seedField.textProperty().addListener((obs, old, text) -> message.setText(""));
        HBox.setHgrow(seedField, Priority.ALWAYS);
        Button randomise = new Button("Randomise");
        randomise.setOnAction(e -> seedField.setText(SeedParser.format(SeedParser.random())));
        HBox seedRow = new HBox(10, seedField, randomise);
        seedRow.setAlignment(Pos.CENTER_LEFT);

        play.setDefaultButton(true);
        play.setOnAction(e -> playSelected());
        play.setPrefHeight(46);
        play.setMinWidth(180);
        play.setStyle("-fx-font-size: 17px;");
        resume.setOnAction(e -> resumeSelected());
        HBox actions = new HBox(10, play, resume);
        actions.setAlignment(Pos.CENTER_LEFT);

        message.setWrapText(true);
        message.getStyleClass().add(Theme.ERROR_CLASS);
        VBox run = Page.card(12, Page.section("Starting host"), hosts,
                Page.section("Seed"), seedRow,
                Page.hint("The same seed always builds the same floors, so a run can be replayed or shared."),
                spacer(), actions, message);
        HBox.setHgrow(run, Priority.ALWAYS);

        HBox columns = new HBox(18, profiles, run);
        Label note = Page.hint(gateway.isServer()
                ? "Profiles are saved by the game server. Runs you play are recorded on your profile."
                : "The game server isn't running, so profiles are kept on this screen only"
                        + " and reset when the game closes.");
        root.body(columns).footer(note);

        seedField.setText(SeedParser.format(SeedParser.random()));
        reload(null);
    }

    private static javafx.scene.layout.Region spacer() {
        javafx.scene.layout.Region r = new javafx.scene.layout.Region();
        VBox.setVgrow(r, Priority.ALWAYS);
        return r;
    }

    /** What each host is like, from the GDD, for its card. */
    private static String hostTraits(String host) {
        return switch (host) {
            case "Guard" -> "30 life · drain 1\nBrace";
            case "Bat" -> "18 life · drain 2\nEcho";
            case "Scout" -> "15 life · drain 1\nFlare, ranged";
            case "Medic" -> "20 life · drain 2\nMend";
            default -> "";
        };
    }

    private ToggleButton hostCard(String host) {
        Label name = new Label(host);
        name.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        Label traits = new Label(hostTraits(host));
        traits.getStyleClass().add(Theme.HINT_CLASS);
        traits.setStyle("-fx-text-alignment: center;");
        VBox face = new VBox(6, portrait(host), name, traits);
        face.setAlignment(Pos.CENTER);
        ToggleButton card = new ToggleButton(null, face);
        card.setToggleGroup(hostGroup);
        card.setUserData(host);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setAccessibleText(host + ": " + hostTraits(host).replace("\n", ", "));
        return card;
    }

    private javafx.scene.Node portrait(String host) {
        var url = getClass().getResource("/characters/hosts/" + host.toLowerCase(java.util.Locale.ROOT)
                + "/idle/idle_00.png");
        if (url == null) {
            return new javafx.scene.layout.Region();
        }
        ImageView view = new ImageView(new Image(url.toExternalForm()));
        view.setFitHeight(78);
        view.setPreserveRatio(true);
        view.setSmooth(true);
        return view;
    }

    // -------------------------------------------------------------- actions

    private void createProfile() {
        prompt("New profile", "Name for the new profile:", "").ifPresent(name ->
                gateway.create(name).whenComplete((created, error) -> onFx(() -> {
                    if (error == null) {
                        message.setText("");
                        reload(created.id());
                    } else {
                        showError(messageFor(error));
                    }
                })));
    }

    private void renameSelected() {
        if (!gateway.canRename()) {
            showError("Renaming profiles isn't available on the server yet.");
            return;
        }
        selected().ifPresent(p -> prompt("Rename profile", "New name for " + p.name() + ":", p.name())
                .ifPresent(name -> gateway.rename(p.id(), name).whenComplete((renamed, error) -> onFx(() -> {
                    if (error == null) {
                        reload(p.id());
                    } else {
                        showError(messageFor(error));
                    }
                }))));
    }

    private static String messageFor(Throwable error) {
        Throwable cause = ApiExceptionHandler.unwrap(error);
        return cause instanceof IllegalArgumentException ? cause.getMessage()
                : ApiExceptionHandler.friendlyMessage(cause);
    }

    private static void onFx(Runnable action) {
        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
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
            confirm.showAndWait().filter(b -> b == ButtonType.OK).ifPresent(b ->
                    gateway.delete(p.id()).whenComplete((done, error) -> onFx(() -> {
                        if (error != null) {
                            showError(messageFor(error));
                        }
                        reload(null);
                    })));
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
                + selectedHost + "  ·  seed " + SeedParser.format(seed.seed()),
                profile.get().name(), seed.seed(), selectedHost,
                gateway.isServer() ? profile.get().id() : null));
    }

    private void resumeSelected() {
        selected().filter(Profile::hasSavedRun).ifPresent(p -> {
            if (!gateway.isServer()) {
                ProfileStore.shared().clearSavedRun(p.id());
            }
            reload(p.id());
            if (gateway.isServer()) {
                screens.show(GamePlayScreen.resumed(screens, p.name() + "  ·  resumed run", p.name(), p.id()));
            } else {
                screens.show(new GamePlayScreen(screens, p.name() + "  ·  resumed run", p.name(),
                        SeedParser.random()));
            }
        });
    }

    // -------------------------------------------------------------- view

    private void reload(String selectId) {
        gateway.list().whenComplete((profiles, error) -> onFx(() -> {
            if (error != null) {
                showError(messageFor(error));
                return;
            }
            show(profiles, selectId);
        }));
    }

    private void show(java.util.List<Profile> profiles, String selectId) {
        list.getItems().setAll(profiles);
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
        rename.setDisable(none || !gateway.canRename());
        delete.setDisable(none);
        play.setDisable(none);
        resume.setDisable(none || !p.hasSavedRun());
        play.setText(none ? "Play" : "Play as " + p.name());
        if (none) {
            details.setText("No profile selected. Create one to start.");
        } else if (gateway.isServer()) {
            details.setText(p.name() + "  ·  scores and history are on the Leaderboard screen");
        } else {
            details.setText(p.name() + "  ·  runs played " + p.runsPlayed() + "  ·  best score " + p.bestScore());
        }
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
