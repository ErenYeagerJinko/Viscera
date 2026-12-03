package com.viscera.client.ui.screen;

import com.viscera.client.ui.audio.SoundEffects;
import com.viscera.client.ui.component.BeliefOverlay;
import com.viscera.client.ui.component.GameHud;
import com.viscera.client.ui.component.TutorialToast;
import com.viscera.client.api.ApiExceptionHandler;
import com.viscera.client.api.ServerConnection;
import com.viscera.client.ui.component.RelicChoiceDialog;
import javafx.application.Platform;
import com.viscera.client.ui.input.SeedParser;
import com.viscera.client.ui.state.ClientSettings;
import com.viscera.client.ui.state.RunRecords;
import com.viscera.client.ui.state.RunRecords.FloorResult;
import com.viscera.client.ui.state.RunRecords.Relic;
import com.viscera.client.ui.state.RunRecords.RunSummary;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.util.Duration;
import com.viscera.client.ui.component.VirtualDpad;
import com.viscera.client.ui.input.GameAction;
import com.viscera.client.ui.input.InputMapper;
import com.viscera.client.ui.input.KeyBindingConfig;
import com.viscera.client.ui.input.PlayerIntent;
import com.viscera.client.ui.render.Camera2D;
import com.viscera.client.ui.render.EffectLayer;
import com.viscera.client.ui.render.Wayfinding;
import com.viscera.client.ui.Theme;
import javafx.scene.paint.Color;
import com.viscera.client.ui.render.SpriteRenderer;
import com.viscera.client.ui.render.SpriteRenderer.Actor;
import com.viscera.client.ui.render.SpriteRenderer.Step;
import com.viscera.client.ui.render.SpriteRenderer.Target;
import com.viscera.client.ui.render.CanvasRenderer;
import com.viscera.client.ui.render.TopDownRenderer;
import com.viscera.client.ui.render.TopDownRenderer.Cell;
import javafx.animation.AnimationTimer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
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
 * The game screen. It plays a real run on the game server ({@link ServerRun});
 * if the server isn't available it says why and falls back to the practice
 * floor ({@link QuickPlayRun}). Keyboard, map clicks, the D-pad and the HUD
 * buttons all go through the same {@link InputMapper}.
 */
public final class GamePlayScreen implements Screen {

    /** Screen pixels per map pixel: tiles are shown 64 pixels wide. */
    private static final double ZOOM = TopDownRenderer.ZOOM;
    /** How much of the way to its target the zoom moves each frame. */
    private static final double ZOOM_EASE = 0.12;
    /** How long the bump into a wall lasts, and how far it pushes. */
    static final double NUDGE_SECONDS = 0.14;
    static final double NUDGE_PIXELS = 6;
    /** How far the off-screen pointers sit from the edge of the map view. */
    private static final double POINTER_INSET = 34;

    /** Seconds the true map stays visible after a recall (GDD). */
    public static final int RECALL_SECONDS = 2;
    /** Pause between the end of a floor and the summary on defeat. */
    public static final Duration END_DELAY = Duration.millis(900);
    /** Duration of the exit door complete animation (door_01 to door_04) on floor clear. */
    public static final Duration DOOR_COMPLETE_DURATION = Duration.seconds(1.8);
    /** Floor of the Warden; clearing it wins the run. */
    public static final int LAST_FLOOR = 5;
    /** How long to wait for the game server before using the practice floor. */
    public static final long SERVER_WAIT_SECONDS = 15;


    private final BorderPane root = new BorderPane();
    private final Button back = new Button("Main menu");
    private final Button pauseButton = new Button("Pause");
    private final Button resumeButton = new Button("Resume");
    private final Button saveOnlyButton = new Button("Save");
    private final Button saveButton = new Button("Save and quit");
    private final Label saveHint = new Label();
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
    private RunView.Outcome pendingFloorOutcome;
    private boolean doorOpening;
    private boolean doorOpenedForFloor;

    private VBox pauseCard;
    private AnimationTimer animation;
    private Timeline hazardFlowTimer;
    private final java.util.Set<String> audibleTelegraphs = new java.util.HashSet<>();
    private boolean audioVisible;
    private boolean paused;

    private RunView run;
    private boolean waiting;
    /** One input that arrived while the server was answering, played next. */
    private PlayerIntent pending;
    /** When the last lie was caught, on the frame clock; far in the past until then. */
    private double lastLieAt = Double.NEGATIVE_INFINITY;
    /** The next floor's preview, held back while the relic is being chosen; null otherwise. */
    private String previewAfterRelic;
    private PlayerIntent lastIntent;
    private double nudgeAt = Double.NEGATIVE_INFINITY;
    private double nudgeX;
    private double nudgeY;
    private final String hostType;
    private final String playerId;
    private final List<FloorResult> clearedFloors = new ArrayList<>();
    /** The run's turn count when the current floor began. */
    private int floorStartTurn;
    /** The floor the view last showed, to notice a new one. */
    private int shownFloor;
    private CanvasRenderer renderer;
    private MapView view;
    private Camera2D camera;
    private Canvas canvas;
    private GameHud hud;
    private final Label cooldownBanner = new Label();
    private PauseTransition cooldownHide;
    private BeliefOverlay overlay;
    private TutorialToast tutorialToast;
    private final InGameTutorial tutorial = new InGameTutorial();
    private VirtualDpad dpad;
    private boolean showingTrueMap;
    /** The zoom the map is drawn at right now; it eases out during a preview and back after. */
    private double zoom = ZOOM;
    /** The part of the map to fit on screen during a preview or recall, in map pixels, or null. */
    private double[] previewBox;
    /** Shift that centres the map when it is narrower or shorter than the view. */
    private double offsetX;
    private double offsetY;
    private javafx.scene.image.WritableImage minimap;
    private int[] exitTile;
    private double clock;
    private double playerHitAt = Double.NEGATIVE_INFINITY;
    private double crawlerHitAt = Double.NEGATIVE_INFINITY;
    private final List<SpriteRenderer.Flourish> flourishes = new ArrayList<>();
    private final List<EffectLayer.Burst> bursts = new ArrayList<>();
    private final List<EffectLayer.Popup> popups = new ArrayList<>();
    private double shakeAt = Double.NEGATIVE_INFINITY;
    private double shakeSeconds;
    private double shakePixels;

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
        this(screens, runLabel, player, seed, "GUARD");
    }

    /** Builds a run screen for a profile with a chosen starting host.
     * @param screens  navigation manager
     * @param runLabel text shown in the header
     * @param player   name shown on the run summary
     * @param seed     run seed
     * @param hostType starting host, for example {@code GUARD}
     */
    public GamePlayScreen(ScreenManager screens, String runLabel, String player, long seed, String hostType) {
        this(screens, runLabel, player, seed, hostType, null);
    }

    /** Builds a run screen whose result is recorded on a server profile.
     * @param screens  navigation manager
     * @param runLabel text shown in the header
     * @param player   name shown on the run summary
     * @param seed     run seed
     * @param hostType starting host, for example {@code GUARD}
     * @param playerId server profile id the run belongs to, or {@code null} for a guest run
     */
    public GamePlayScreen(ScreenManager screens, String runLabel, String player, long seed, String hostType,
                          String playerId) {
        this(screens, runLabel, player, seed, hostType, playerId, null, false, null);
    }

    public GamePlayScreen(ScreenManager screens, String runLabel, String player, long seed, String hostType,
                          String playerId, boolean seedRun) {
        this(screens, runLabel, player, seed, hostType, playerId, null, seedRun, null);
    }

    public GamePlayScreen(ScreenManager screens, String runLabel, String player, long seed, String hostType,
                          String playerId, boolean seedRun, String seedTheme) {
        this(screens, runLabel, player, seed, hostType, playerId, null, seedRun, seedTheme);
    }

    /**
     * Opens a profile's saved run, resumed on the game server where it was left.
     * If it can't be resumed the reason is shown instead of a practice floor.
     *
     * @param screens  navigation manager
     * @param runLabel text shown in the header
     * @param player   name shown on the run summary
     * @param playerId server profile whose saved run to resume
     * @return the screen
     */
    public static GamePlayScreen resumed(ScreenManager screens, String runLabel, String player, String playerId) {
        return new GamePlayScreen(screens, runLabel, player, 0L, null, playerId, playerId, false, null);
    }

    private GamePlayScreen(ScreenManager screens, String runLabel, String player, long seed, String hostType,
                           String playerId, String resumeFor, boolean seedRun, String seedTheme) {
        this.playerId = playerId;
        this.screens = screens;
        this.player = player;
        this.seed = seed;
        this.hostType = hostType == null ? "GUARD" : hostType.toUpperCase(java.util.Locale.ROOT);
        root.setPadding(Insets.EMPTY);
        back.setOnAction(event -> screens.back());
        pauseButton.setOnAction(event -> pause());
        heading.setText("Floor 1   ·   Section 1 / 4");
        heading.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        Label runName = new Label(runLabel);
        runName.getStyleClass().add(com.viscera.client.ui.Theme.HINT_CLASS);
        String pillBtn = "-fx-background-color: rgba(255, 255, 255, 0.08); -fx-border-color: rgba(255, 255, 255, 0.30);"
                + " -fx-border-radius: 999px; -fx-background-radius: 999px; -fx-padding: 4px 12px; -fx-font-size: 12px;";
        pauseButton.setStyle(pillBtn);
        back.setStyle(pillBtn);
        HBox header = new HBox(10, heading, runName, pauseButton, back);
        header.setAlignment(Pos.CENTER);
        header.setMaxWidth(Region.USE_PREF_SIZE);
        header.setMaxHeight(Region.USE_PREF_SIZE);
        header.setPadding(new Insets(6, 14, 6, 14));
        header.setStyle("-fx-background-color: rgba(11, 10, 15, 0.58); -fx-background-radius: 999px;"
                + " -fx-border-color: rgba(255, 255, 255, 0.16); -fx-border-radius: 999px;");
        StackPane.setAlignment(header, Pos.TOP_CENTER);
        StackPane.setMargin(header, new Insets(14, 16, 0, 16));
        pauseLayer.getChildren().add(header);
        root.addEventFilter(KeyEvent.KEY_PRESSED, event -> onKey(event, screens));
        pauseButton.setDisable(true);
        boolean resuming = resumeFor != null;
        Label starting = new Label(resuming ? "Resuming your saved run..." : "Starting a run on the game server...");
        starting.getStyleClass().add("subtitle");
        root.setCenter(starting);
        ServerConnection.whenReady()
                .thenCompose(api -> resuming ? ServerRun.resume(api, resumeFor)
                        : ServerRun.start(api, seed, this.hostType, this.playerId, seedRun, seedTheme))
                .orTimeout(SERVER_WAIT_SECONDS, java.util.concurrent.TimeUnit.SECONDS)
                .whenComplete((serverRun, error) -> onFx(() -> {
                    if (error == null) {
                        startRun(screens, serverRun, resuming ? "Run resumed where you saved it." : null);
                    } else if (resuming) {
                        Label failed = new Label("⚠ " + whyNoServer(error));
                        failed.setWrapText(true);
                        failed.getStyleClass().add("error");
                        root.setCenter(failed);
                    } else {
                        startRun(screens, new QuickPlayRun(), "⚠ " + whyNoServer(error)
                                + " Playing the practice floor instead.");
                    }
                }));
    }

    private static String whyNoServer(Throwable error) {
        Throwable cause = ApiExceptionHandler.unwrap(error);
        if (cause instanceof java.util.concurrent.TimeoutException) {
            return ServerConnection.problem() == null ? "The game server took too long." : ServerConnection.problem();
        }
        return ApiExceptionHandler.friendlyMessage(cause);
    }

    private static void onFx(Runnable action) {
        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
    }

    private void startRun(ScreenManager screens, RunView chosen, String note) {
        try {
            buildRun(screens, chosen, note);
            pauseButton.setDisable(false);
            if (run.previewSeconds() > 0) {
                showServerTrueMap("Section preview"); // the run opens with the first section's preview
            }
            if (animation != null && root.getScene() != null) {
                animation.start();
                startHazardFlow();
            }
            root.requestFocus();
        } catch (RuntimeException ex) {
            Label error = new Label("⚠ " + ex.getMessage());
            error.setWrapText(true);
            error.getStyleClass().add("error");
            root.setCenter(error);
        }
    }

    private void buildRun(ScreenManager screens, RunView chosen, String note) {
        run = chosen;
        floorStartTurn = run.turn();
        shownFloor = run.floorNumber();
        // the view is chosen when the run starts; changing it in Settings applies to the next run
        view = MapView.of(settings.isometricView(), run.width(), run.height());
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
        if (!settings.showTutorialTips() || playerId != null) {
            tutorial.disableForRun();
        }
        tutorialToast = new TutorialToast(
                () -> {
                    tutorial.dismissCurrent();
                    tutorialToast.hideTip();
                    root.requestFocus();
                },
                () -> {
                    tutorial.disableForRun();
                    settings.setShowTutorialTips(false);
                    tutorialToast.hideTip();
                    root.requestFocus();
                });
        StackPane.setAlignment(tutorialToast, Pos.TOP_CENTER);
        StackPane.setMargin(tutorialToast, new Insets(64, 16, 16, 16));

        hud = new GameHud(bindings, this::onAction);
        dpad = new VirtualDpad(this::onAction);
        VBox actionBar = hud.actionBar();
        HBox controls = new HBox(18, actionBar, dpad);
        controls.setAlignment(Pos.BOTTOM_RIGHT);
        controls.setPickOnBounds(false);
        controls.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        StackPane.setAlignment(hud, Pos.TOP_RIGHT);
        StackPane.setMargin(hud, new Insets(16, 16, 0, 0));
        StackPane.setAlignment(controls, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(controls, new Insets(0, 18, 18, 0));

        cooldownBanner.setVisible(false);
        cooldownBanner.setManaged(false);
        cooldownBanner.setMouseTransparent(true);
        cooldownBanner.setStyle("-fx-background-color: rgba(11, 10, 15, 0.78); -fx-text-fill: #F2ECE8;"
                + " -fx-border-color: rgba(255, 255, 255, 0.28); -fx-border-radius: 999px;"
                + " -fx-background-radius: 999px; -fx-padding: 7px 16px; -fx-font-size: 13px;");
        StackPane.setAlignment(cooldownBanner, Pos.BOTTOM_CENTER);
        StackPane.setMargin(cooldownBanner, new Insets(0, 0, 28, 0));

        // keep the top header pill above the viewport, and float HUD/controls over the full-screen map
        javafx.scene.Node topHeader = pauseLayer.getChildren().isEmpty() ? null : pauseLayer.getChildren().get(0);
        pauseLayer.getChildren().clear();
        pauseLayer.getChildren().addAll(viewport, overlay);
        if (topHeader != null) {
            pauseLayer.getChildren().add(topHeader);
        }
        pauseLayer.getChildren().addAll(hud, controls, cooldownBanner, tutorialToast);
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

        refreshView(null);
        animation = new AnimationTimer() {
            @Override
            public void handle(long now) {
                clock = now / 1e9;
                frameCamera();
                renderer.setHighContrast(settings.highContrast());
                GraphicsContext gc = canvas.getGraphicsContext2D();
                gc.save();
                if (!settings.reducedMotion()) {
                    double[] offset = shakeOffset(clock - shakeAt, shakeSeconds, shakePixels);
                    double push = nudgeOffset(clock - nudgeAt);
                    gc.translate(offset[0] + nudgeX * push, offset[1] + nudgeY * push);
                }
                gc.scale(zoom, zoom); // normally 64 px a tile; further out during a preview
                gc.translate(offsetX, offsetY);
                renderer.render(gc, clock, settings.reducedMotion(), camera);
                gc.restore();
                drawWayfinding(gc);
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
            if (action == GameAction.ABILITY && !run.hostless()) {
                int cd = run.cooldown();
                if (cd > 0) {
                    showCooldownNotice("Ability on cooldown: " + cd + (cd == 1 ? " turn left." : " turns left."));
                }
            }
            return;
        }
        play(intent.get());
    }

    private void showCooldownNotice(String message) {
        cooldownBanner.setText(message);
        cooldownBanner.setManaged(true);
        cooldownBanner.setVisible(true);
        if (cooldownHide != null) {
            cooldownHide.stop();
        }
        cooldownHide = new PauseTransition(Duration.seconds(2));
        cooldownHide.setOnFinished(e -> {
            cooldownBanner.setVisible(false);
            cooldownBanner.setManaged(false);
        });
        cooldownHide.play();
    }

    private void onMapClick(MouseEvent event) {
        if (paused || run == null || showingTrueMap) {
            return;
        }
        int[] tile = view.tileAt(event.getX() / zoom - offsetX + Math.round(camera.x()),
                event.getY() / zoom - offsetY + Math.round(camera.y()));
        int tileX = tile[0];
        int tileY = tile[1];
        mapper.fromTileClick(tileX, tileY, run.inputContext()).ifPresent(this::play);
    }

    private void play(PlayerIntent intent) {
        if (showingTrueMap || runEnding) {
            return; // ignore input while the true map is shown
        }
        if (isSteppingOntoExit(intent) && !doorOpenedForFloor) {
            if (!doorOpening) {
                startExitDoorOpening();
            }
            return;
        }
        if (waiting) {
            // a key pressed while the server answers isn't lost: the latest one waits its turn
            pending = intent;
            return;
        }
        waiting = true;
        lastIntent = intent;
        run.play(intent).whenComplete((outcome, error) -> onFx(() -> {
            waiting = false;
            if (error != null) {
                playCue("ui/ui_error_buzz.mp3");
                pending = null;
            } else {
                handle(outcome);
            }
            PlayerIntent next = pending;
            pending = null;
            if (next != null && !paused) {
                play(next);
            }
        }));
    }

    private boolean isSteppingOntoExit(PlayerIntent intent) {
        if (intent == null || !"MOVE".equals(intent.commandType()) || run == null) {
            return false;
        }
        int tx = run.playerX();
        int ty = run.playerY();
        switch (intent.direction() == null ? "" : intent.direction()) {
            case "UP" -> ty--;
            case "DOWN" -> ty++;
            case "LEFT" -> tx--;
            case "RIGHT" -> tx++;
            default -> {
                return false;
            }
        }
        final int targetX = tx;
        final int targetY = ty;
        return run.beliefCells().stream()
                .anyMatch(c -> c.x() == targetX && c.y() == targetY && c.terrain() == TopDownRenderer.Terrain.EXIT);
    }

    private void startExitDoorOpening() {
        doorOpening = true;
        if (renderer != null) {
            renderer.startDoorOpenAnimation(clock);
        }
        playCue("progression/door_hydraulic_open.wav");
        overlay.showSticky("Opening exit door...");
        PauseTransition openTimer = new PauseTransition(DOOR_COMPLETE_DURATION);
        openTimer.setOnFinished(e -> {
            doorOpening = false;
            doorOpenedForFloor = true;
            if (!runEnding && !paused) {
                overlay.hide();
            }
        });
        openTimer.play();
    }

    private void handle(RunView.Outcome outcome) {
        java.util.Set<String> currentTelegraphs = new java.util.HashSet<>();
        boolean newTelegraph = false;
        for (RunView.ActorState actor : run.actors()) {
            if (!actor.isPlayer() && !actor.vacant() && actor.targetX() >= 0 && actor.targetY() >= 0) {
                String key = actor.art() + ":" + actor.x() + ":" + actor.y() + ":" + actor.targetX() + ":" + actor.targetY();
                currentTelegraphs.add(key);
                newTelegraph |= !audibleTelegraphs.contains(key);
            }
        }
        audibleTelegraphs.clear();
        audibleTelegraphs.addAll(currentTelegraphs);
        if (newTelegraph && !run.gameOver() && !run.floorComplete()) playCue("enemies/telegraph_ping.mp3");
        if (outcome.playerHit()) {
            playerHitAt = clock;
        }
        if (outcome.crawlerHit()) {
            crawlerHitAt = clock;
        }
        flourishes.removeIf(f -> f.over(clock));
        bursts.removeIf(b -> EffectLayer.over(b.started(), clock));
        popups.removeIf(p -> EffectLayer.over(p.started(), clock));
        for (RunView.Effect e : outcome.effects()) {
            if (e.strip().equals("eject")) playCue("parasite/parasite_eject.mp3");
            if (e.strip().equals("ability")) {
                String cue = switch (e.art()) {
                    case GUARD -> "Shockwave".equalsIgnoreCase(run.abilityName()) ? "shockwave" : "brace";
                    case BAT -> "echo";
                    case SCOUT -> "Piercing Shot".equalsIgnoreCase(run.abilityName()) ? "piercing_shot" : "flare";
                    case MEDIC -> "mend";
                    case MINER -> "shockwave";
                    case DIVER, GHOST -> "echo";
                    default -> null;
                };
                if (cue != null) playCue("abilities/ability_" + cue + ".mp3");
            }
            flourishes.add(new SpriteRenderer.Flourish(e.art(), e.strip(), e.x(), e.y(), clock));
            String burst = burstFor(e);
            if (burst != null) {
                bursts.add(new EffectLayer.Burst(burst, e.x(), e.y(), clock));
            }
            boolean hostDied = e.strip().equals("death") && switch (e.art()) {
                case GUARD, BAT, SCOUT, MEDIC, DIVER, GHOST, MINER -> true;
                default -> false;
            };
            if (hostDied) {
                playCue("hosts/host_collapse.mp3");
                shake(0.30, 7); // the player's own host went down
            }
        }
        for (RunView.LifeChange c : outcome.lifeChanges()) {
            popups.add(new EffectLayer.Popup(c.amount(), c.player(), c.x(), c.y(), clock));
        }
        if (outcome.messages().contains(LogText.WALL) && lastIntent != null) {
            nudge(lastIntent.direction());
        }
        boolean possessed = outcome.effects().stream().anyMatch(e -> e.strip().equals("possess"));
        boolean killed = outcome.effects().stream().anyMatch(e -> e.strip().equals("death") && switch (e.art()) {
            case GUARD, BAT, SCOUT, MEDIC, DIVER, GHOST, MINER -> false;
            default -> true;
        });
        boolean ending = !runEnding && (run.gameOver() || run.floorComplete());
        SoundEffects.Sound sound = soundFor(ending && run.gameOver(), ending && run.floorComplete(),
                outcome.lieCaught(), possessed, killed, outcome.playerHit(), outcome.crawlerHit(),
                outcome.messages().contains(LogText.WALL), outcome.turnTaken());
        if (sound != null) {
            if (sound == SoundEffects.Sound.STEP) {
                if (run.actors().stream().anyMatch(a -> a.isPlayer() && a.moved())) {
                    String step = run.hostless() ? "parasite/parasite_slither.ogg" : switch (run.hostName().toLowerCase(java.util.Locale.ROOT)) {
                        case "guard", "miner", "diver" -> "hosts/step_heavy.mp3";
                        case "bat" -> "hosts/step_bat_claws.mp3";
                        default -> "hosts/step_light.mp3";
                    };
                    playCue(step);
                }
            } else playSound(sound);
        }
        boolean repeatLie = outcome.lieCaught() && BeliefOverlay.isRepeat(clock - lastLieAt);
        if (outcome.playerHit()) {
            for (Cell cell : run.beliefCells()) {
                if (!cell.believed() && cell.x() == run.playerX() && cell.y() == run.playerY()) {
                    String hazard = switch (cell.terrain()) {
                        case SPIKES -> "spikes_spring.wav";
                        case POISON_VENT -> "poison_sizzle.mp3";
                        case DEEP_WATER -> "water_splash.mp3";
                        default -> null;
                    };
                    if (hazard != null) playCue("hazards/" + hazard);
                }
            }
        }
        if (outcome.lieCaught()) {
            bursts.add(new EffectLayer.Burst("lie_caught", run.playerX(), run.playerY(), clock));
            if (!repeatLie) {
                shake(0.20, 6);
            }
            lastLieAt = clock;
        } else if (outcome.playerHit()) {
            shake(0.15, 4);
        }
        boolean deferFloorTransition = run.floorComplete() && !runEnding && run instanceof ServerRun;
        if (deferFloorTransition) {
            // Keep the cleared floor and its theme on screen while its exit door animates 1..4 for 1.8s.
            pendingFloorOutcome = outcome;
            hud.setSkipBlocked(true);
        } else {
            refreshView(outcome);
        }
        if (outcome.lieCaught()) {
            overlay.showLieCaught(run.hostless() ? run.liesToEject() : run.lies(),
                    run.liesToEject(), settings.reducedMotion() || repeatLie);
        }
        if (outcome.recall() && run.trueCells() == null) {
            bursts.add(new EffectLayer.Burst("echo_pulse", run.playerX(), run.playerY(), clock));
            // a server preview or recall: the response already holds the true map of the section
            boolean recalled = outcome.messages().stream().anyMatch(m -> m.toLowerCase(java.util.Locale.ROOT)
                    .contains("recall"));
            if (run.floorComplete() && !runEnding) {
                // the step onto the exit also brings the next floor's preview: it waits until the
                // relic is chosen, so it isn't spent behind the dialog and the "cleared" banner
                // below can't cancel its countdown (which would leave input blocked for good)
                previewAfterRelic = "Section preview";
            } else {
                showServerTrueMap(recalled ? "Recall" : "Section preview");
            }
        } else if (outcome.recall() && run.trueCells() != null) {
            bursts.add(new EffectLayer.Burst("echo_pulse", run.playerX(), run.playerY(), clock));
            showingTrueMap = true;
            previewBox = boxOf(run.trueCells());
            CanvasRenderer memory = renderer;
            renderer = newRenderer(run.trueCells());
            renderer.continueFrom(memory, clock, false, settings.reducedMotion());
            renderer.setActors(actors(false));
            playCue("belief/recall_warp.mp3");
            overlay.showTrueMap("Recall", RECALL_SECONDS, () -> {
                showingTrueMap = false;
                previewBox = null;
                CanvasRenderer sight = renderer;
                renderer = newRenderer(run.beliefCells());
                renderer.continueFrom(sight, clock, false, settings.reducedMotion());
                renderer.setActors(actors(false));
                updateTutorial(false);
            });
            updateTutorial(false);
        }
        if ((run.floorComplete() || run.gameOver()) && !runEnding) {
            runEnding = true;
            if (tutorialToast != null) {
                tutorialToast.hideTip();
            }
            boolean practice = run instanceof QuickPlayRun;
            boolean floorWasComplete = run.floorComplete();
            int clearedFloor = (floorWasComplete && run instanceof ServerRun)
                    ? Math.max(1, run.floorNumber() - 1) : run.floorNumber();
            boolean won = floorWasComplete && (practice || clearedFloor >= LAST_FLOOR);
            boolean playDoorAnimationNow = floorWasComplete && !doorOpenedForFloor;
            if (playDoorAnimationNow && renderer != null) {
                renderer.startDoorOpenAnimation(clock);
            }
            if (won) playCue("progression/victory_stinger.mp3");
            overlay.showSticky(run.gameOver() ? "⚠ Run over." : "Floor " + clearedFloor + " cleared!");
            PauseTransition beat = new PauseTransition(playDoorAnimationNow ? DOOR_COMPLETE_DURATION : END_DELAY);
            beat.setOnFinished(e -> {
                if (floorWasComplete) {
                    offerRelic(clearedFloor, won);
                } else {
                    showSummary();
                }
            });
            beat.play();
        }
    }

    /**
     * The one sound a turn makes: when several things happen at once, the one that matters most
     * is heard, so a busy turn doesn't turn into noise.
     *
     * @param lost        the run was lost this turn
     * @param cleared     the floor was cleared this turn
     * @param lie         a lie was caught
     * @param possessed   the parasite took over a host
     * @param killed      an enemy died
     * @param hurt        the player's body took damage
     * @param hit         the player's attack landed
     * @param bump        the player walked into a wall
     * @param step        a turn passed
     * @return the sound to play, or null for none
     */
    static SoundEffects.Sound soundFor(boolean lost, boolean cleared, boolean lie, boolean possessed, boolean killed,
                                       boolean hurt, boolean hit, boolean bump, boolean step) {
        if (lost) {
            return SoundEffects.Sound.DEATH;
        } else if (cleared) {
            return SoundEffects.Sound.FLOOR_CLEAR;
        } else if (lie) {
            return SoundEffects.Sound.LIE;
        } else if (possessed) {
            return SoundEffects.Sound.POSSESS;
        } else if (killed) {
            return SoundEffects.Sound.KILL;
        } else if (hurt) {
            return SoundEffects.Sound.HURT;
        } else if (hit) {
            return SoundEffects.Sound.HIT;
        } else if (bump) {
            return SoundEffects.Sound.BUMP;
        }
        return step ? SoundEffects.Sound.STEP : null;
    }

    /**
     * Keeps the true map from the server on screen for its preview time, with a
     * countdown, then asks for the normal belief view again. Input is ignored
     * meanwhile, like the server does until the preview is over (GDD).
     */
    private void showServerTrueMap(String title) {
        if ("Recall".equals(title)) playCue("belief/recall_warp.mp3");
        else playSound(SoundEffects.Sound.REVEAL);
        showingTrueMap = true;
        hud.setSkipBlocked(true);
        updateTutorial(false);
        // the true map arrives as the tiles that aren't shimmering: fit those on screen
        previewBox = boxOf(run.beliefCells().stream().filter(c -> !c.believed()).toList());
        int seconds = Math.max(1, Math.round(run.previewSeconds()));
        overlay.showTrueMap(title, seconds, () -> run.refresh().whenComplete((back, error) -> onFx(() -> {
            showingTrueMap = false;
            previewBox = null;
            hud.setSkipBlocked(runEnding || run.gameOver() || run.floorComplete());
            if (error == null) {
                handle(back);
            }
        })));
    }

    private void offerRelic(int floor, boolean runWon) {
        List<String> owned = clearedFloors.stream().map(FloorResult::relic).filter(java.util.Objects::nonNull)
                .map(name -> RunRecords.catalog().stream().filter(r -> r.name().equals(name)).findFirst()
                        .map(Relic::id).orElse(name)).toList();
        RelicChoiceDialog dialog = new RelicChoiceDialog(floor, RunRecords.offer(runSeed(), floor, owned));
        if (root.getScene() != null) {
            dialog.initOwner(root.getScene().getWindow());
        }
        // show() rather than showAndWait(): this runs from an animation callback
        boolean[] handled = {false};
        dialog.setOnHidden(e -> {
            // a Dialog can report "hidden" twice; a second pass would record the floor again and
            // hide the overlay, cancelling the next floor's preview and leaving input blocked
            if (handled[0]) {
                return;
            }
            handled[0] = true;
            Relic relic = dialog.getResult();
            if (relic != null) {
                playCue("progression/relic_acquire.mp3");
                if (run instanceof ServerRun serverRun) {
                    // the relic's effect lives on the server for the rest of the run
                    serverRun.chooseRelic(relic.id());
                }
            }
            // the server counts turns over the whole run; a floor's score needs that floor's own turns
            clearedFloors.add(new FloorResult(floor, run.hostLifeLeft(), run.turn() - floorStartTurn, run.par(),
                    run.floorLies(),
                    relic == null ? null : relic.name()));
            if (runWon || run.gameOver()) {
                showSummary();
            } else {
                // a server run carries on: move the view to the next floor now that the door flow finished
                overlay.hide();
                runEnding = false;
                if (pendingFloorOutcome != null) {
                    RunView.Outcome nextOutcome = pendingFloorOutcome;
                    pendingFloorOutcome = null;
                    refreshView(nextOutcome);
                }
                if (previewAfterRelic != null) {
                    String title = previewAfterRelic;
                    previewAfterRelic = null;
                    showServerTrueMap(title);
                }
            }
        });
        dialog.show();
    }

    private void showSummary() {
        boolean practice = run instanceof QuickPlayRun;
        boolean victory = run.floorComplete() && (practice || run.floorNumber() >= LAST_FLOOR);
        if (run instanceof ServerRun serverRun) {
            ServerConnection.client().ifPresent(api -> api.endRun(serverRun.runId(), victory));
        }
        LogText.Ending ending = run.gameOver() && !victory ? run.ending() : null;
        int clearedLies = clearedFloors.stream().mapToInt(FloorResult::liesCaught).sum();
        int totalRunLies = run.floorComplete() ? clearedLies : clearedLies + run.floorLies();
        long clearedScore = clearedFloors.stream().mapToLong(FloorResult::score).sum();
        int currentTurns = Math.max(0, run.turn() - floorStartTurn);
        long partialScore = run.floorComplete() ? 0 : Math.max(0L, currentTurns * 5L - run.floorLies() * 15L);
        long totalRunScore = clearedScore + partialScore;
        screens.replace(new RunSummaryScreen(screens, new RunSummary(runSeed(), player, clearedFloors,
                run.hostsUsed(), victory, ending == null ? null : ending.cause(), ending == null ? null : ending.tip(),
                run.floorNumber(), totalRunLies, totalRunScore)));
    }

    // -------------------------------------------------------------- view

    private void refreshView(RunView.Outcome outcome) {
        updateMusic();
        boolean floorChanged = run.floorNumber() != shownFloor;
        if (floorChanged) {
            shownFloor = run.floorNumber();
            floorStartTurn = run.turn();
            doorOpening = false;
            doorOpenedForFloor = false;
        }
        if (run.width() != view.columns() || run.height() != view.rows() || floorChanged) {
            // a new floor or a different size: rebuild the view and camera
            view = MapView.of(view.isometric(), run.width(), run.height());
            camera = new Camera2D(view.pixelWidth(), view.pixelHeight(), canvas.getWidth() / zoom,
                    canvas.getHeight() / zoom);
            renderer = newRenderer(run.beliefCells());
            recentre(true);
        } else if (outcome != null && outcome.terrainChanged() && !showingTrueMap) {
            // the new map carries on from the old one: changed tiles develop or fade, a caught lie cracks
            CanvasRenderer previous = renderer;
            renderer = newRenderer(run.beliefCells());
            renderer.continueFrom(previous, clock, outcome.lieCaught(), settings.reducedMotion());
        }
        renderer.setFocus(run.playerX(), run.playerY());
        hud.setSkipBlocked(showingTrueMap || runEnding || run.gameOver() || run.floorComplete());
        List<Cell> known = run.beliefCells();
        minimap = Wayfinding.minimap(run.width(), run.height(), known);
        exitTile = known.stream().filter(c -> c.terrain() == TopDownRenderer.Terrain.EXIT).findFirst()
                .map(c -> new int[]{c.x(), c.y()}).orElse(null);
        heading.setText("Floor " + run.floorNumber() + "   ·   Section " + (run.sectionIndex() + 1) + " / 4");
        renderer.setActors(actors(outcome != null && outcome.turnTaken()));
        renderer.setFlourishes(flourishes);
        renderer.setEffects(bursts, popups);
        recentre(false);
        List<String> activeRelics = clearedFloors.stream()
                .map(FloorResult::relic)
                .filter(java.util.Objects::nonNull)
                .toList();
        hud.update(new GameHud.Snapshot(run.hostName(), run.life(), run.maxLife(), run.hostless(), run.trust(),
                run.turn(), run.par(), run.recalls(), run.lies(), run.liesToEject(), run.ejectUnlocked(),
                run.abilityName(), run.cooldown(), run.enemyName(), run.enemyHp(), run.enemyMaxHp(), activeRelics));
        updateTutorial(outcome != null && outcome.lieCaught());
        canvas.setAccessibleText("You are the " + run.hostName() + ". Faded tiles are your host's memory and may be wrong;"
                + " clear tiles you have seen for yourself.");
    }

    private void updateTutorial(boolean lieCaught) {
        if (run == null || tutorialToast == null || runEnding) {
            return;
        }
        InGameTutorial.Tip tip = tutorial.update(new InGameTutorial.Context(
                showingTrueMap,
                run.hostless(),
                run.life(),
                run.ejectUnlocked(),
                lieCaught,
                run.enemyName() != null,
                run.abilityName(),
                run.cooldown() == 0,
                bindings.describe(GameAction.ATTACK),
                bindings.describe(GameAction.ABILITY),
                bindings.describe(GameAction.RECALL),
                bindings.describe(GameAction.EJECT)
        ));
        if (tip == null) {
            tutorialToast.hideTip();
        } else {
            tutorialToast.showTip(tip, settings.reducedMotion());
            // Show the guide at the start of Quick Play only, not in between turns
            tutorial.disableForRun();
        }
    }

    private List<Actor> actors(boolean animateMoves) {
        List<Actor> list = new ArrayList<>();
        for (RunView.ActorState a : run.actors()) {
            List<Target> targets = a.targetX() >= 0 ? List.of(new Target(a.targetX(), a.targetY())) : List.of();
            boolean enemy = switch (a.art()) {
                case CRAWLER, SENTRY, BOMBER, HUNTER, LEECH, SPITTER, TANK, WARDEN -> true;
                default -> false;
            };
            double hitAt = a.isPlayer() ? playerHitAt : enemy ? crawlerHitAt : Double.NEGATIVE_INFINITY;
            Step step = animateMoves && a.moved() ? new Step(a.fromX(), a.fromY(), clock) : null;
            Target next = a.nextX() >= 0 ? new Target(a.nextX(), a.nextY()) : null;
            list.add(new Actor(a.art(), a.x(), a.y(), targets, hitAt, step, a.vacant(), next));
        }
        return list;
    }

    /** The effects-pack burst that goes with an animation, or null.
     * @param e the animation
     * @return the burst's effect name
     */
    static String burstFor(RunView.Effect e) {
        return switch (e.strip()) {
            // a host's fall plays on its own (with a shake); a burst would hide it
            case "death" -> switch (e.art()) {
                case BOMBER -> "bomber_explosion";
                case CRAWLER, SENTRY, HUNTER, LEECH, SPITTER, TANK, WARDEN -> "damage";
                default -> null;
            };
            case "possess" -> "possession";
            case "ability" -> switch (e.art()) {
                case GUARD -> "brace";
                case BAT -> "echo_pulse";
                case SCOUT -> "flare";
                case MEDIC -> "mend";
                case MINER -> "seismic_slam";
                case DIVER, GHOST -> "echo_pulse";
                default -> null;
            };
            default -> null;
        };
    }

    /** A short push of the view toward a wall the player walked into, so the bump is felt. */
    private void nudge(String direction) {
        if (direction == null) {
            return;
        }
        switch (direction.toUpperCase(java.util.Locale.ROOT)) {
            case "UP" -> { nudgeX = 0; nudgeY = -1; }
            case "DOWN" -> { nudgeX = 0; nudgeY = 1; }
            case "LEFT" -> { nudgeX = -1; nudgeY = 0; }
            case "RIGHT" -> { nudgeX = 1; nudgeY = 0; }
            default -> { return; }
        }
        nudgeAt = clock;
    }

    /** How far, in screen pixels, the view is pushed this long after a bump: out and straight back. */
    static double nudgeOffset(double elapsed) {
        return elapsed >= 0 && elapsed < NUDGE_SECONDS ? NUDGE_PIXELS * Math.sin(Math.PI * elapsed / NUDGE_SECONDS) : 0;
    }

    private void shake(double seconds, double pixels) {
        // a stronger shake already running wins
        double left = shakeSeconds - (clock - shakeAt);
        if (left > 0 && shakePixels * left / shakeSeconds >= pixels) {
            return;
        }
        shakeAt = clock;
        shakeSeconds = seconds;
        shakePixels = pixels;
    }

    /** How far the view is pushed by a shake: a quick wobble that dies away to nothing.
     * @param elapsed seconds since the shake began
     * @param seconds how long it lasts
     * @param pixels how far it pushes at first
     * @return {x, y} in screen pixels; {0, 0} outside the shake
     */
    static double[] shakeOffset(double elapsed, double seconds, double pixels) {
        if (!(elapsed >= 0 && elapsed < seconds) || pixels <= 0) {
            return new double[]{0, 0};
        }
        double fall = 1 - elapsed / seconds;
        double size = pixels * fall * fall;
        return new double[]{size * Math.sin(elapsed * 97), size * Math.cos(elapsed * 71)};
    }

    /**
     * The box of the map, in map pixels, around some tiles and the player, padded by a tile;
     * the whole map when there are none.
     */
    private double[] boxOf(List<Cell> cells) {
        if (cells == null || cells.isEmpty()) {
            return new double[]{0, 0, view.pixelWidth(), view.pixelHeight()};
        }
        double x0 = Double.MAX_VALUE, y0 = Double.MAX_VALUE, x1 = -Double.MAX_VALUE, y1 = -Double.MAX_VALUE;
        List<int[]> tiles = new ArrayList<>();
        cells.forEach(c -> tiles.add(new int[]{c.x(), c.y()}));
        tiles.add(new int[]{run.playerX(), run.playerY()});
        for (int[] t : tiles) {
            double cx = view.centerX(t[0], t[1]), cy = view.centerY(t[0], t[1]);
            x0 = Math.min(x0, cx);
            y0 = Math.min(y0, cy);
            x1 = Math.max(x1, cx);
            y1 = Math.max(y1, cy);
        }
        double pad = TopDownRenderer.TILE_SIZE * 1.5;
        return new double[]{x0 - pad, y0 - pad - (view.isometric() ? 24 : 0), x1 + pad, y1 + pad};
    }

    /**
     * Each frame: ease the zoom toward the normal view or, during a preview, toward one that fits
     * the section, and keep the camera on the player or on that section. Reduced motion jumps.
     */
    private void frameCamera() {
        double w = canvas.getWidth(), h = canvas.getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        double[] box = previewBox;
        double target = box == null ? ZOOM : Wayfinding.fitZoom(w, h, box[2] - box[0], box[3] - box[1], ZOOM);
        boolean instant = settings.reducedMotion();
        zoom = instant || Math.abs(target - zoom) < 0.002 ? target : zoom + (target - zoom) * ZOOM_EASE;
        camera.resize(w / zoom, h / zoom);
        if (box != null) {
            camera.centerOn((box[0] + box[2]) / 2, (box[1] + box[3]) / 2);
        } else {
            camera.centerOn(view.centerX(run.playerX(), run.playerY()), view.centerY(run.playerX(), run.playerY()));
        }
        camera.update(instant);
        // a map smaller than the view sits in the middle rather than in the top left corner
        offsetX = Math.max(0, (w / zoom - view.pixelWidth()) / 2);
        offsetY = Math.max(0, (h / zoom - view.pixelHeight()) / 2);
    }

    /** Where a tile's centre is on screen. */
    private double[] onScreen(int x, int y) {
        return new double[]{(view.centerX(x, y) - camera.x() + offsetX) * zoom,
                (view.centerY(x, y) - camera.y() + offsetY) * zoom};
    }

    /**
     * Draws the minimap and the pointers toward the exit and, while hostless, toward the
     * nearest host the player has seen. Hidden during a preview, which shows the map itself.
     */
    private void drawWayfinding(GraphicsContext gc) {
        if (run == null || minimap == null || showingTrueMap || zoom < ZOOM - 0.05) {
            return;
        }
        double w = canvas.getWidth(), h = canvas.getHeight();
        double[] visible = view.isometric() ? null : new double[]{
                (camera.x() - offsetX) / TopDownRenderer.TILE_SIZE, (camera.y() - offsetY) / TopDownRenderer.TILE_SIZE,
                (camera.x() - offsetX + w / zoom) / TopDownRenderer.TILE_SIZE,
                (camera.y() - offsetY + h / zoom) / TopDownRenderer.TILE_SIZE};
        List<int[]> hosts = run.rememberedHosts();
        Wayfinding.drawMinimap(gc, minimap, 18, 18,
                new int[]{run.playerX(), run.playerY()}, hosts, visible);

        if (exitTile != null) {
            double[] at = onScreen(exitTile[0], exitTile[1]);
            double[] edge = Wayfinding.edgePoint(w, h, at[0], at[1], POINTER_INSET);
            if (edge != null) {
                Wayfinding.drawPointer(gc, edge, "Exit " + Wayfinding.tiles(run.playerX(), run.playerY(),
                        exitTile[0], exitTile[1]), Color.web(Theme.SHIMMER));
            }
        }
        if (run.hostless()) {
            int[] nearest = null;
            int best = Integer.MAX_VALUE;
            for (int[] host : hosts) {
                int d = Math.abs(host[0] - run.playerX()) + Math.abs(host[1] - run.playerY());
                if (d < best) {
                    best = d;
                    nearest = host;
                }
            }
            if (nearest != null) {
                double[] at = onScreen(nearest[0], nearest[1]);
                double[] edge = Wayfinding.edgePoint(w, h, at[0], at[1], POINTER_INSET);
                if (edge != null) {
                    Wayfinding.drawPointer(gc, edge, "Host " + best, Color.web(Theme.PARASITE));
                }
            }
        }
    }

    private void recentre(boolean instant) {
        if (canvas == null || run == null) {
            return;
        }
        camera.resize(canvas.getWidth() / zoom, canvas.getHeight() / zoom);
        camera.centerOn(view.centerX(run.playerX(), run.playerY()), view.centerY(run.playerX(), run.playerY()));
        if (instant) {
            camera.update(true);
        }
    }

    private CanvasRenderer newRenderer(List<Cell> cells) {
        String theme = run != null ? run.floorTheme() : "hospital";
        CanvasRenderer next = view.renderer(cells, theme);
        if (run != null) {
            next.setFocus(run.playerX(), run.playerY());
        }
        return next;
    }

    // -------------------------------------------------------------- pause

    private VBox createPauseCard(ScreenManager screens) {
        Label small = new Label("GAME");
        small.getStyleClass().add(com.viscera.client.ui.Theme.EYEBROW_CLASS);
        Label title = new Label("Paused");
        title.getStyleClass().add(com.viscera.client.ui.Theme.SCREEN_TITLE_CLASS);
        saveHint.setWrapText(true);
        saveHint.getStyleClass().add(com.viscera.client.ui.Theme.HINT_CLASS);
        resumeButton.setDefaultButton(true);
        resumeButton.getStyleClass().add(com.viscera.client.ui.Theme.PRIMARY_CLASS);
        resumeButton.setOnAction(event -> resume());
        saveOnlyButton.setOnAction(event -> saveCheckpoint());
        saveButton.setOnAction(event -> saveAndQuit(screens));
        Button menuButton = new Button("Quit to main menu");
        menuButton.getStyleClass().add(com.viscera.client.ui.Theme.GHOST_CLASS);
        menuButton.setOnAction(event -> screens.back());
        for (Button b : List.of(resumeButton, saveOnlyButton, saveButton, menuButton)) {
            b.setMaxWidth(Double.MAX_VALUE);
        }
        HBox.setHgrow(saveOnlyButton, Priority.ALWAYS);
        HBox.setHgrow(saveButton, Priority.ALWAYS);
        HBox saveRow = new HBox(10, saveOnlyButton, saveButton);
        VBox card = new VBox(12, small, title, resumeButton, saveRow, saveHint, menuButton);
        VBox.setMargin(small, new Insets(0, 0, -10, 0));
        VBox.setMargin(resumeButton, new Insets(8, 0, 0, 0));
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(28));
        card.setMaxWidth(380);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        card.getStyleClass().add(com.viscera.client.ui.Theme.CARD_CLASS);
        card.setStyle("-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.6), 32, 0.2, 0, 8);");
        card.setAccessibleText("Paused. Resume play, save and quit, or return to the main menu.");
        return card;
    }

    /** The seed the run really uses: the server's when it says, otherwise the one this screen was given. */
    private long runSeed() {
        return run instanceof ServerRun serverRun && serverRun.seed() != 0 ? serverRun.seed() : seed;
    }

    /** Saving needs a run on the server that belongs to a profile (guests can't save, GDD). */
    private boolean canSave() {
        return run instanceof ServerRun && playerId != null && !playerId.isBlank();
    }

    private void refreshSaveOption() {
        boolean can = canSave();
        saveOnlyButton.setDisable(!can);
        saveOnlyButton.setAccessibleHelp(can ? "Saves a checkpoint on your profile and returns to the game."
                : "Saving needs a profile run on the game server.");
        saveButton.setDisable(!can);
        saveButton.setAccessibleHelp(can ? "Saves this run on your profile and returns to the menu."
                : "Saving needs a profile run on the game server.");
        saveHint.getStyleClass().remove("error");
        if (can) {
            saveHint.setText("Save keeps a checkpoint while you keep playing; Save and quit returns to the menu.");
        } else if (run instanceof ServerRun) {
            saveHint.setText("Guest runs can't be saved. Pick a profile to save your runs.");
        } else {
            saveHint.setText("The practice floor can't be saved.");
        }
    }

    /** Saves a checkpoint on the server and returns immediately to gameplay. */
    private void saveCheckpoint() {
        if (!(run instanceof ServerRun serverRun) || !canSave()) {
            return;
        }
        saveOnlyButton.setDisable(true);
        saveButton.setDisable(true);
        saveHint.setText("Saving checkpoint...");
        serverRun.saveCheckpoint().whenComplete((ok, error) -> onFx(() -> {
            saveOnlyButton.setDisable(!canSave());
            saveButton.setDisable(!canSave());
            if (error != null) {
                saveHint.setText("⚠ " + ApiExceptionHandler.friendlyMessage(error));
                saveHint.getStyleClass().add("error");
                return;
            }
            resume();
            showCooldownNotice("Game saved.");
        }));
    }

    /** Saves the run on the server, then leaves; the run is closed there, so it isn't ended or scored. */
    private void saveAndQuit(ScreenManager screens) {
        if (!(run instanceof ServerRun serverRun) || !canSave()) {
            return;
        }
        saveOnlyButton.setDisable(true);
        saveButton.setDisable(true);
        saveHint.setText("Saving...");
        serverRun.save().whenComplete((ok, error) -> onFx(() -> {
            if (error != null) {
                saveOnlyButton.setDisable(!canSave());
                saveButton.setDisable(!canSave());
                saveHint.setText("⚠ " + ApiExceptionHandler.friendlyMessage(error));
                saveHint.getStyleClass().add("error");
                return;
            }
            if (animation != null) {
                animation.stop();
            }
            stopHazardFlow();
            screens.back();
        }));
    }

    private void pause() {
        if (paused || pauseCard == null) {
            return;
        }
        paused = true;
        SoundEffects.stop();
        refreshSaveOption();
        pauseShade.setManaged(true);
        pauseShade.setVisible(true);
        pauseCard.setManaged(true);
        pauseCard.setVisible(true);
        if (animation != null) {
            animation.stop();
        }
        stopHazardFlow();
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
        startHazardFlow();
    }

    private void startHazardFlow() {
        if (hazardFlowTimer == null) {
            hazardFlowTimer = new Timeline(new KeyFrame(Duration.seconds(2), e -> {
                if (!paused && !showingTrueMap && !runEnding && !waiting && run != null && isOnHazard()) {
                    play(PlayerIntent.of(GameAction.SKIP));
                }
            }));
            hazardFlowTimer.setCycleCount(Timeline.INDEFINITE);
        }
        hazardFlowTimer.play();
    }

    private void stopHazardFlow() {
        if (hazardFlowTimer != null) {
            hazardFlowTimer.stop();
        }
    }

    private boolean isOnHazard() {
        if (run == null) {
            return false;
        }
        int px = run.playerX();
        int py = run.playerY();
        for (Cell cell : run.beliefCells()) {
            if (cell.x() == px && cell.y() == py) {
                return switch (cell.terrain()) {
                    case SPIKES, POISON_VENT, DEEP_WATER -> true;
                    default -> false;
                };
            }
        }
        return false;
    }

    @Override
    public Parent root() {
        return root;
    }

    @Override
    public String title() {
        return "Viscera | Quick Play";
    }

    private void playCue(String path) {
        if (audioVisible && !paused) SoundEffects.playPack(path);
    }

    private void playSound(SoundEffects.Sound sound) {
        if (audioVisible && !paused) SoundEffects.play(sound);
    }

    private void updateMusic() {
        if (!audioVisible || run == null) return;
        com.viscera.client.ui.audio.MusicPlayer.play(run.floorNumber() >= LAST_FLOOR
                ? "bgm_warden_encounter" : switch (run.floorTheme()) {
                    case "factory" -> "bgm_industrial_guts";
                    case "monster_home", "forest" -> "bgm_deep_sanctum";
                    default -> "bgm_shallow_caverns";
                });
    }

    @Override
    public void onShow() {
        audioVisible = true;
        updateMusic();
        // keep focus off the buttons so Space and arrows drive the game
        root.requestFocus();
        if (!paused && animation != null) {
            animation.start();
            startHazardFlow();
        }
    }

    @Override
    public void onHide() {
        audioVisible = false;
        SoundEffects.stop();
        if (animation != null) {
            animation.stop();
        }
        stopHazardFlow();
        if (overlay != null) {
            overlay.hide();
        }
    }
}
