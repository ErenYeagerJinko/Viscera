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
import javafx.geometry.Insets;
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
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.util.List;
import java.util.Optional;

/**
 * Pick, create, rename or delete a profile, choose a seed and a starting
 * host, then play or resume. Uses the game server's profiles when it runs,
 * otherwise a local list that resets when the game closes.
 */
public final class ProfileSelectScreen implements Screen {

    /** Hosts a run can start in; the GDD default is the Guard. */
    public static final List<String> HOSTS = List.of("Guard", "Medic", "Bat", "Miner", "Diver", "Scout", "Ghost");

    private final ScreenManager screens;
    private final ProfileGateway gateway;
    private final Page root;
    private final ListView<Profile> list = new ListView<>();
    private final Label details = new Label();
    private final Label message = new Label();
    private final TextField seedField = new TextField();
    private final ToggleGroup hostGroup = new ToggleGroup();
    private final HBox hosts = new HBox(10);
    private String selectedHost = HOSTS.get(0);
    private final Button rename = new Button("Rename");
    private final Button delete = new Button("Delete");
    private final Button play = Page.primary("Play Campaign");
    private final Button playSeed = new Button("Play Seed Run");
    private final Button resume = new Button("Resume saved run");
    private final javafx.scene.control.ComboBox<String> seedThemeBox = new javafx.scene.control.ComboBox<>();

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
                name.setStyle("-fx-font-size: 15.5px; -fx-font-weight: bold; -fx-text-fill: #F2ECE8;");
                Region gap = new Region();
                HBox.setHgrow(gap, Priority.ALWAYS);
                HBox line = new HBox(10, name, gap);
                line.setAlignment(Pos.CENTER_LEFT);
                if (!gateway.isServer()) {
                    Label best = new Label("Best " + String.format("%,d", p.bestScore()));
                    best.getStyleClass().add(Theme.HINT_CLASS);
                    line.getChildren().add(best);
                }
                if (p.hasSavedRun()) {
                    Label saved = new Label("SAVED");
                    saved.getStyleClass().add(Theme.CHIP_CLASS);
                    saved.setStyle("-fx-text-fill: " + Theme.SHIMMER + ";");
                    line.getChildren().add(saved);
                }
                setText(null);
                setGraphic(line);
                setAccessibleText(p.name() + (p.hasSavedRun() ? ", has a saved run" : ""));
            }
        });
        list.setPlaceholder(Page.emptyState("No profiles yet.", "Create one to keep your scores."));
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
        manage.getChildren().forEach(n -> {
            Button b = (Button) n;
            b.setMinWidth(Region.USE_PREF_SIZE);
            b.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(b, Priority.ALWAYS);
        });
        details.getStyleClass().add(Theme.HINT_CLASS);
        details.setWrapText(true);
        VBox profiles = Page.card(10, Page.section("Profiles"), Page.rule(), list, details, manage);
        profiles.setPrefWidth(390);
        profiles.setMinWidth(350);

        // starting host: a card for each, with its portrait and what makes it different
        Label hostBrief = new Label();
        hostBrief.setWrapText(true);
        hostBrief.setMinHeight(Region.USE_PREF_SIZE);
        hostBrief.setPrefWidth(100);
        hostBrief.getStyleClass().add(Theme.DIM_CLASS);
        hostBrief.setMaxWidth(Double.MAX_VALUE);
        hostBrief.setStyle("-fx-background-color: rgba(10, 8, 15, 0.72); -fx-border-color: rgba(255, 255, 255, 0.06);"
                + " -fx-border-radius: 4px; -fx-background-radius: 4px; -fx-padding: 10px 14px; -fx-font-size: 13.5px;");

        for (String host : HOSTS) {
            ToggleButton card = hostCard(host);
            hosts.getChildren().add(card);
        }
        javafx.scene.control.ScrollPane hostScroll = new javafx.scene.control.ScrollPane(hosts);
        hostScroll.setHbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.AS_NEEDED);
        hostScroll.setVbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.NEVER);
        hostScroll.setFitToHeight(true);
        hostScroll.setPannable(true);
        hostScroll.setMinHeight(190);
        hostScroll.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-border-color: transparent;");
        hostGroup.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null) {
                if (old != null) {
                    old.setSelected(true); // one host is always chosen
                }
            } else {
                selectedHost = (String) now.getUserData();
                hostBrief.setText(hostDescription(selectedHost));
            }
        });
        ((ToggleButton) hosts.getChildren().get(0)).setSelected(true);
        hostBrief.setText(hostDescription(selectedHost));

        seedField.setPromptText("e.g. 12345 or 0x5EED");
        seedField.setAccessibleText("Seed");
        seedField.textProperty().addListener((obs, old, text) -> message.setText(""));
        HBox.setHgrow(seedField, Priority.ALWAYS);
        Button randomise = new Button("Randomise");
        javafx.scene.control.Tooltip seedTip = new javafx.scene.control.Tooltip(
                "Random seeds are for custom fun runs! Campaign mode is the main game.");
        seedTip.setShowDelay(javafx.util.Duration.millis(40));
        randomise.setTooltip(seedTip);
        randomise.setOnAction(e -> seedField.setText(SeedParser.format(SeedParser.random())));
        seedThemeBox.getItems().addAll("monster_home", "hospital", "factory", "forest", "boss_floor", "ruins");
        seedThemeBox.setValue("monster_home");
        seedThemeBox.setAccessibleText("Custom seed floor type");
        HBox seedRow = new HBox(10, seedField, randomise, seedThemeBox);
        seedRow.setAlignment(Pos.CENTER_LEFT);

        play.setDefaultButton(true);
        play.setOnAction(e -> playSelected(false));
        play.setPrefHeight(46);
        play.setMinWidth(160);
        play.setStyle("-fx-font-size: 15.5px;");
        playSeed.setOnAction(e -> playSelected(true));
        playSeed.setPrefHeight(46);
        resume.setOnAction(e -> resumeSelected());
        resume.setPrefHeight(46);
        HBox actions = new HBox(10, play, playSeed, resume);
        actions.setAlignment(Pos.CENTER_LEFT);

        message.setWrapText(true);
        message.getStyleClass().add(Theme.ERROR_CLASS);
        VBox run = Page.card(12, Page.section("Starting host"), Page.rule(), hostScroll, hostBrief,
                Page.section("Seed & Mode"), Page.rule(), seedRow,
                Page.hint("Campaign mode is the main game (Floors 1–5). Random seeds are for custom fun runs — pick a floor type above."),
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

    /** Minimum floor reached required to unlock a host as a starting choice. */
    private static int requiredFloor(String host) {
        return switch (host) {
            case "Bat", "Miner" -> 2;
            case "Diver", "Scout" -> 3;
            case "Ghost" -> 4;
            default -> 1;
        };
    }

    /** What each host's stats line says, from the GDD. */
    private static String hostStats(String host) {
        return switch (host) {
            case "Guard" -> "60 life · drain 1";
            case "Medic" -> "40 life · drain 2";
            case "Bat" -> "36 life · 1/2 moves";
            case "Miner" -> "52 life · drain 1";
            case "Diver" -> "56 life · drain 1";
            case "Scout" -> "30 life · 1/3 moves";
            case "Ghost" -> "32 life · drain 1";
            default -> "";
        };
    }

    /** Signature ability label for the host badge. */
    private static String hostAbility(String host) {
        return switch (host) {
            case "Guard" -> "Brace";
            case "Medic" -> "Mend";
            case "Bat" -> "Echo";
            case "Miner" -> "Seismic Slam";
            case "Diver" -> "Hydro Blast";
            case "Scout" -> "Flare · Ranged";
            case "Ghost" -> "Phase";
            default -> "";
        };
    }

    private ToggleButton hostCard(String host) {
        Label name = new Label(host);
        name.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #F2ECE8;");
        Label stats = new Label(hostStats(host));
        stats.getStyleClass().add(Theme.HINT_CLASS);
        Label ability = new Label(hostAbility(host).toUpperCase(java.util.Locale.ROOT));
        ability.getStyleClass().add(Theme.CHIP_CLASS);
        ability.setStyle("-fx-font-size: 10.5px; -fx-text-fill: " + Theme.SHIMMER + ";");
        int req = requiredFloor(host);
        Label lock = new Label(req > 1 ? "Unlock: Floor " + req : "Starter");
        lock.getStyleClass().add(Theme.HINT_CLASS);
        lock.setStyle("-fx-font-size: 10.5px;");
        VBox face = new VBox(6, portrait(host), name, stats, ability, lock);
        face.setAlignment(Pos.CENTER);
        ToggleButton card = new ToggleButton(null, face);
        card.setToggleGroup(hostGroup);
        card.setUserData(host);
        card.setMinWidth(138);
        card.setPrefWidth(148);
        card.setAccessibleText(host + ": " + hostStats(host) + ", " + hostAbility(host));
        return card;
    }

    /** Tactical summary shown below the host plaques when selected. */
    private static String hostDescription(String host) {
        return switch (host) {
            case "Guard" -> "Guard — High vitality frontline vessel. Brace absorbs incoming damage while you map the floor.";
            case "Medic" -> "Medic — Field surgeon host. Mend restores 10 lost vitality when the parasite drains it thin.";
            case "Bat" -> "Bat — Agile nocturnal scout. Echo pings nearby rooms and corridors through fog and lies.";
            case "Miner" -> "Miner — Armored drill operator. Seismic Slam unleashes a 3×3 shockwave around you.";
            case "Diver" -> "Diver — Heavy aquatic suit. Waterwalk ignores deep water; Hydro Blast strikes up to 3 tiles away.";
            case "Scout" -> "Scout — Fragile ranged recon. Flare reveals hidden threats from a safe distance.";
            case "Ghost" -> "Ghost — Spectral host. Phase grants 3 charges to slip through walls, hazards, or attacks.";
            default -> "";
        };
    }

    private javafx.scene.Node portrait(String host) {
        var url = com.viscera.client.ui.ResourceLoader.url(getClass(),
                "/character/hosts/" + host.toLowerCase(java.util.Locale.ROOT) + "/idle/idle_01.png");
        StackPane pedestal = new StackPane();
        pedestal.setMinSize(84, 84);
        pedestal.setMaxSize(84, 84);
        pedestal.setStyle("-fx-background-color: radial-gradient(center 50% 50%, radius 65%, rgba(125, 227, 209, 0.24),"
                + " rgba(12, 9, 18, 0.90)); -fx-background-radius: 6px;"
                + " -fx-border-color: rgba(255, 255, 255, 0.10); -fx-border-radius: 6px;");
        if (url != null) {
            ImageView view = new ImageView(new Image(url.toExternalForm()));
            view.setFitHeight(70);
            view.setPreserveRatio(true);
            view.setSmooth(true);
            view.setEffect(new DropShadow(12, Color.rgb(125, 227, 209, 0.28)));
            pedestal.getChildren().add(view);
        }
        return pedestal;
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
            if (root.getScene() != null && root.getScene().getWindow() != null) {
                confirm.initOwner(root.getScene().getWindow());
            }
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

    private void playSelected(boolean customSeed) {
        Optional<Profile> profile = selected();
        if (profile.isEmpty()) {
            showError("Pick or create a profile first.");
            return;
        }
        long runSeed;
        String seedTheme = null;
        if (customSeed) {
            SeedParser.Result parsed = SeedParser.parse(seedField.getText());
            if (!parsed.valid()) {
                showError(parsed.error());
                seedField.requestFocus();
                return;
            }
            runSeed = parsed.seed();
            seedTheme = seedThemeBox.getValue();
        } else {
            runSeed = SeedParser.random();
        }
        screens.show(new GamePlayScreen(screens, profile.get().name() + "  ·  "
                + selectedHost + (customSeed ? "  ·  seed " + SeedParser.format(runSeed) : "  ·  Campaign"),
                profile.get().name(), runSeed, selectedHost,
                gateway.isServer() ? profile.get().id() : null, customSeed, seedTheme));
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
        playSeed.setDisable(none);
        resume.setDisable(none || !p.hasSavedRun());
        play.setText(none ? "Play Campaign" : "Campaign as " + p.name());
        int unlockedFloor = none ? 1 : Math.max(1, p.highestFloor());
        for (javafx.scene.Node node : hosts.getChildren()) {
            if (node instanceof ToggleButton card && card.getUserData() instanceof String host) {
                boolean locked = unlockedFloor < requiredFloor(host);
                card.setDisable(locked);
                card.setOpacity(locked ? 0.85 : 1.0);
                if (locked && card.isSelected()) {
                    ((ToggleButton) hosts.getChildren().get(0)).setSelected(true);
                }
            }
        }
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
        if (root.getScene() != null && root.getScene().getWindow() != null) {
            dialog.initOwner(root.getScene().getWindow());
        }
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
