package com.viscera.client.ui.screen;

import com.viscera.client.ui.component.BeliefOverlay;
import com.viscera.client.ui.component.GameHud;
import com.viscera.client.ui.component.MessageLogView;
import com.viscera.client.ui.component.RelicChoiceDialog;
import com.viscera.client.ui.input.SeedParser;
import com.viscera.client.ui.state.ClientSettings;
import com.viscera.client.ui.state.RunRecords;
import com.viscera.client.ui.state.RunRecords.FloorResult;
import com.viscera.client.ui.state.RunRecords.Relic;
import com.viscera.client.ui.state.RunRecords.RunSummary;
import javafx.animation.PauseTransition;
import javafx.util.Duration;
import com.viscera.client.ui.component.VirtualDpad;
import com.viscera.client.ui.input.GameAction;
import com.viscera.client.ui.input.InputMapper;
import com.viscera.client.ui.input.KeyBindingConfig;
import com.viscera.client.ui.input.PlayerIntent;
import com.viscera.client.ui.render.Camera2D;
import com.viscera.client.ui.render.GameArt;
import com.viscera.client.ui.render.SpriteRenderer.Actor;
import com.viscera.client.ui.render.SpriteRenderer.Step;
import com.viscera.client.ui.render.SpriteRenderer.Target;
import com.viscera.client.ui.render.CanvasRenderer;
import com.viscera.client.ui.render.TopDownRenderer.Cell;
import javafx.animation.AnimationTimer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Quick Play screen. Until the client is connected to the server it plays a
 * local mock run ({@link QuickPlayRun}). Keyboard, map clicks, the D-pad and
 * the HUD buttons all go through the same {@link InputMapper}.
 */
public final class GamePlayScreen implements Screen {

    /** Seconds the true map stays visible after a recall (GDD). */
    public static final int RECALL_SECONDS = 2;
    /** Pause between the end of a floor and the relic choice, so the last move can be seen. */
    public static final Duration END_DELAY = Duration.millis(900);


    private final BorderPane root = new BorderPane();
    private final Button back = new Button("Main menu");
    private final Button pauseButton = new Button("Pause");
    private final Button resumeButton = new Button("Resume");
    private final StackPane pauseLayer = new StackPane();
    private final Region pauseShade = new Region();
    private final Label heading = new Label();
    private final ClientSettings settings = ClientSettings.shared();
    private final KeyBindingConfig bindings = settings.keys();
    private final InputMapper mapper = new InputMapper(bindings);
    private final ScreenManager screens;
    private final String player;
    private final long seed;
    private boolean runEnding;

    private VBox pauseCard;
    private AnimationTimer animation;
    private boolean paused;

    private QuickPlayRun run;
    private CanvasRenderer renderer;
    private MapView view;
    private Camera2D camera;
    private Canvas canvas;
    private GameHud hud;
    private MessageLogView log;
    private BeliefOverlay overlay;
    private VirtualDpad dpad;
    private boolean showingTrueMap;
    private double clock;
    private double playerHitAt = Double.NEGATIVE_INFINITY;
    private double crawlerHitAt = Double.NEGATIVE_INFINITY;

    /** Builds a new guest run screen.
     * @param screens navigation manager
     */
    public GamePlayScreen(ScreenManager screens) {
        this(screens, "Guest run", "Guest", SeedParser.random());
    }

    /** Builds a run screen for a profile.
     * @param screens  navigation manager
     * @param runLabel text shown in the header, for example the profile, host and seed
     * @param player   name shown on the run summary
     * @param seed     run seed, shown on the run summary
     */
    public GamePlayScreen(ScreenManager screens, String runLabel, String player, long seed) {
        this.screens = screens;
        this.player = player;
        this.seed = seed;
        root.setPadding(new Insets(16));
        back.setOnAction(event -> screens.back());
        pauseButton.setOnAction(event -> pause());
        heading.setText("Floor 1   ·   Section 1 / 4");
        heading.getStyleClass().add("subtitle");
        Region space = new Region();
        HBox.setHgrow(space, Priority.ALWAYS);
        HBox header = new HBox(14, heading, space, new Label(runLabel), pauseButton, back);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(0, 0, 12, 0));
        root.setTop(header);
        root.addEventFilter(KeyEvent.KEY_PRESSED, event -> onKey(event, screens));
        try {
            buildRun(screens);
        } catch (IllegalStateException ex) {
            pauseButton.setDisable(true);
            Label error = new Label("⚠ " + ex.getMessage());
            error.setWrapText(true);
            error.getStyleClass().add("error");
            root.setCenter(error);
        }
    }

    private void buildRun(ScreenManager screens) {
        run = new QuickPlayRun();
        // the view is chosen when the run starts; changing it in Settings applies to the next run
        view = MapView.of(settings.isometricView(), QuickPlayFixture.WIDTH, QuickPlayFixture.HEIGHT);
        renderer = newRenderer(run.beliefCells());
        camera = new Camera2D(view.pixelWidth(), view.pixelHeight(), 0, 0);
        canvas = new Canvas();
        canvas.setManaged(false);
        Pane viewport = new Pane(canvas);
        canvas.widthProperty().bind(viewport.widthProperty());
        canvas.heightProperty().bind(viewport.heightProperty());
        viewport.widthProperty().addListener(obs -> recentre(true));
        viewport.heightProperty().addListener(obs -> recentre(true));
        canvas.addEventHandler(MouseEvent.MOUSE_CLICKED, this::onMapClick);

        overlay = new BeliefOverlay();
        pauseLayer.getChildren().addAll(viewport, overlay);
        pauseLayer.setAccessibleText("Pause menu");
        pauseShade.setStyle("-fx-background-color: rgba(11, 10, 15, 0.82);");
        pauseShade.setVisible(false);
        pauseShade.setManaged(false);
        pauseLayer.getChildren().add(pauseShade);
        pauseCard = createPauseCard(screens);
        pauseCard.setVisible(false);
        pauseCard.setManaged(false);
        pauseLayer.getChildren().add(pauseCard);
        StackPane.setAlignment(pauseCard, Pos.CENTER);
        root.setCenter(pauseLayer);

        hud = new GameHud(bindings, this::onAction);
        dpad = new VirtualDpad(this::onAction);
        VBox side = new VBox(12, hud, dpad);
        side.setPadding(new Insets(0, 8, 0, 0));
        // on short screens (e.g. a laptop at 150% scaling) the HUD scrolls instead of pushing the log off screen
        javafx.scene.control.ScrollPane sideScroll = new javafx.scene.control.ScrollPane(side);
        sideScroll.setFitToWidth(true);
        sideScroll.setHbarPolicy(javafx.scene.control.ScrollPane.ScrollBarPolicy.NEVER);
        sideScroll.setPrefWidth(246);
        sideScroll.setMinHeight(0);
        sideScroll.setFocusTraversable(false);
        root.setRight(sideScroll);

        log = new MessageLogView(List.of(
                "Floor 1 entered. You possess the Guard.",
                "Section preview ended. Unverified terrain shimmers."));
        VBox logBox = new VBox(5, new Label("Message log"), log);
        logBox.setPadding(new Insets(12, 0, 0, 0));
        root.setBottom(logBox);

        refreshView(null);
        animation = new AnimationTimer() {
            @Override
            public void handle(long now) {
                clock = now / 1e9;
                camera.update(settings.reducedMotion());
                renderer.render(canvas.getGraphicsContext2D(), clock, settings.reducedMotion(), camera);
            }
        };
    }

    // -------------------------------------------------------------- input

    private void onKey(KeyEvent event, ScreenManager screens) {
        if (event.getCode() == KeyCode.ESCAPE) {
            if (pauseCard == null) {
                screens.back();
            } else if (paused) {
                resume();
            } else {
                pause();
            }
            event.consume();
            return;
        }
        if (paused || run == null) {
            return;
        }
        Optional<GameAction> action = bindings.actionFor(event.getCode());
        if (action.isPresent()) {
            event.consume();
            onAction(action.get());
        }
    }

    private void onAction(GameAction action) {
        if (paused || run == null) {
            return;
        }
        Optional<PlayerIntent> intent = mapper.fromAction(action, run.inputContext());
        if (intent.isEmpty()) {
            log.add(switch (action) {
                case ATTACK -> "No enemy in range.";
                case ABILITY -> run.hostless() ? "You need a host to use abilities." : "Your ability isn't ready.";
                default -> "You can't do that right now.";
            });
            return;
        }
        play(intent.get());
    }

    private void onMapClick(MouseEvent event) {
        if (paused || run == null || showingTrueMap) {
            return;
        }
        int[] tile = view.tileAt(event.getX() + Math.round(camera.x()), event.getY() + Math.round(camera.y()));
        int tileX = tile[0];
        int tileY = tile[1];
        mapper.fromTileClick(tileX, tileY, run.inputContext()).ifPresent(this::play);
    }

    private void play(PlayerIntent intent) {
        if (showingTrueMap) {
            return; // like the server, ignore gameplay input while the true map is shown
        }
        QuickPlayRun.Outcome outcome = run.apply(intent);
        outcome.messages().forEach(log::add);
        if (outcome.playerHit()) {
            playerHitAt = clock;
        }
        if (outcome.crawlerHit()) {
            crawlerHitAt = clock;
        }
        refreshView(outcome);
        if (outcome.lieCaught()) {
            overlay.showLieCaught(run.hostless() ? QuickPlayRun.LIES_TO_EJECT : run.lies(),
                    QuickPlayRun.LIES_TO_EJECT, settings.reducedMotion());
        }
        if (outcome.recall()) {
            showingTrueMap = true;
            renderer = newRenderer(run.trueCells());
            renderer.setActors(actors(false));
            overlay.showTrueMap("Recall", RECALL_SECONDS, () -> {
                showingTrueMap = false;
                renderer = newRenderer(run.beliefCells());
                renderer.setActors(actors(false));
            });
        }
        if ((run.floorComplete() || run.gameOver()) && !runEnding) {
            runEnding = true;
            overlay.showSticky(run.floorComplete() ? "Floor cleared!" : "⚠ Run over.");
            PauseTransition beat = new PauseTransition(END_DELAY);
            beat.setOnFinished(e -> {
                if (run.floorComplete()) {
                    offerRelic();
                } else {
                    showSummary(null);
                }
            });
            beat.play();
        }
    }

    private void offerRelic() {
        RelicChoiceDialog dialog = new RelicChoiceDialog(1, RunRecords.offer(seed, 1, List.of()));
        if (root.getScene() != null) {
            dialog.initOwner(root.getScene().getWindow());
        }
        // show() rather than showAndWait(): this runs from an animation callback
        dialog.setOnHidden(e -> {
            Relic relic = dialog.getResult();
            if (relic != null) {
                log.add("You take " + relic.name() + ".");
            }
            showSummary(relic);
        });
        dialog.show();
    }

    private void showSummary(Relic relic) {
        List<FloorResult> floors = run.floorComplete()
                ? List.of(new FloorResult(1, run.hostLifeLeft(), run.turn(), run.par(), run.floorLies(),
                        relic == null ? null : relic.name()))
                : List.of();
        screens.replace(new RunSummaryScreen(screens, new RunSummary(seed, player, floors, run.hostsUsed(), false)));
    }

    // -------------------------------------------------------------- view

    private void refreshView(QuickPlayRun.Outcome outcome) {
        if (outcome != null && outcome.terrainChanged() && !showingTrueMap) {
            renderer = newRenderer(run.beliefCells());
        }
        renderer.setActors(actors(outcome != null && outcome.turnTaken()));
        recentre(false);
        int crawlerHp = run.crawlerHp();
        hud.update(new GameHud.Snapshot(run.hostName(), run.life(), run.maxLife(), run.hostless(), run.trust(),
                run.turn(), run.par(), run.recalls(), run.lies(), QuickPlayRun.LIES_TO_EJECT, run.ejectUnlocked(),
                run.abilityName(), run.cooldown(), crawlerHp > 0 ? "Crawler" : null, crawlerHp,
                QuickPlayRun.CRAWLER_HP));
        canvas.setAccessibleText("You are the " + run.hostName() + ". Shimmering tiles are unverified.");
    }

    private List<Actor> actors(boolean animateMoves) {
        List<Actor> list = new ArrayList<>();
        for (QuickPlayRun.ActorState a : run.actors()) {
            List<Target> targets = a.targetX() >= 0 ? List.of(new Target(a.targetX(), a.targetY())) : List.of();
            double hitAt = a.isPlayer() ? playerHitAt : a.art() == GameArt.CRAWLER ? crawlerHitAt
                    : Double.NEGATIVE_INFINITY;
            Step step = animateMoves && a.moved() ? new Step(a.fromX(), a.fromY(), clock) : null;
            list.add(new Actor(a.art(), a.x(), a.y(), targets, hitAt, step));
        }
        return list;
    }

    private void recentre(boolean instant) {
        if (canvas == null || run == null) {
            return;
        }
        camera.resize(canvas.getWidth(), canvas.getHeight());
        camera.centerOn(view.centerX(run.playerX(), run.playerY()), view.centerY(run.playerX(), run.playerY()));
        if (instant) {
            camera.update(true);
        }
    }

    private CanvasRenderer newRenderer(List<Cell> cells) {
        return view.renderer(cells);
    }

    // -------------------------------------------------------------- pause

    private VBox createPauseCard(ScreenManager screens) {
        Label title = new Label("Paused");
        title.getStyleClass().add("subtitle");
        Label saveHint = new Label("Saving is unavailable in this guest preview.");
        saveHint.setWrapText(true);
        resumeButton.setDefaultButton(true);
        resumeButton.setOnAction(event -> resume());
        Button saveButton = new Button("Save and quit");
        saveButton.setDisable(true);
        saveButton.setAccessibleHelp("Saving requires a connected profile run.");
        Button menuButton = new Button("Main menu");
        menuButton.setOnAction(event -> screens.back());
        VBox card = new VBox(12, title, saveHint, resumeButton, saveButton, menuButton);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(28));
        card.setMaxWidth(360);
        card.setStyle("-fx-background-color: #201923; -fx-border-color: #5a3c4f;"
                + " -fx-border-width: 1px; -fx-background-radius: 6px; -fx-border-radius: 6px;");
        card.setAccessibleText("Paused. Resume play, return to the main menu, or review save availability.");
        return card;
    }

    private void pause() {
        if (paused || pauseCard == null) {
            return;
        }
        paused = true;
        pauseShade.setManaged(true);
        pauseShade.setVisible(true);
        pauseCard.setManaged(true);
        pauseCard.setVisible(true);
        if (animation != null) {
            animation.stop();
        }
        resumeButton.requestFocus();
    }

    private void resume() {
        if (!paused) {
            return;
        }
        paused = false;
        pauseShade.setVisible(false);
        pauseShade.setManaged(false);
        pauseCard.setVisible(false);
        pauseCard.setManaged(false);
        root.requestFocus();
        if (animation != null) {
            animation.start();
        }
    }

    @Override
    public Parent root() {
        return root;
    }

    @Override
    public String title() {
        return "Viscera | Quick Play";
    }

    @Override
    public void onShow() {
        // keep focus off the buttons so Space and arrows drive the game
        root.requestFocus();
        if (!paused && animation != null) {
            animation.start();
        }
    }

    @Override
    public void onHide() {
        if (animation != null) {
            animation.stop();
        }
        if (overlay != null) {
            overlay.hide();
        }
    }
}
