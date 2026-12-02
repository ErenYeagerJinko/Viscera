package com.viscera.client.ui.screen;

import com.viscera.client.ui.Theme;
import com.viscera.client.ui.state.ClientSettings;
import javafx.animation.Animation;
import javafx.animation.AnimationTimer;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * The opening screen: realistic weathered title with viscous arterial drips,
 * clean matte navigation buttons, subtle mouse parallax, and drifting cave spores.
 */
public class MainMenuScreen implements Screen {

    private final ScreenManager screens;
    private final StackPane root = new StackPane();
    private final Button quickPlay;
    private final List<Button> menuButtons = new ArrayList<>();
    private final Canvas spores = new Canvas();
    private final Canvas logoCanvas = new Canvas(440, 128);

    private AnimationTimer animTimer;
    private ScaleTransition bgBreath;
    private double mouseNormX = 0;
    private double mouseNormY = 0;
    private double parallaxX = 0;
    private double parallaxY = 0;

    /**
     * Builds the main menu.
     *
     * @param screens manager used to open the other screens
     * @param onExit  called when the player picks Exit
     */
    public MainMenuScreen(ScreenManager screens, Runnable onExit) {
        this.screens = screens;

        Region art = new Region();
        art.setOpacity(1.0);
        applyBackground(art, ClientSettings.shared().menuBackground());
        bgBreath = new ScaleTransition(Duration.seconds(16), art);
        bgBreath.setFromX(1.02);
        bgBreath.setFromY(1.02);
        bgBreath.setToX(1.07);
        bgBreath.setToY(1.07);
        bgBreath.setAutoReverse(true);
        bgBreath.setCycleCount(Animation.INDEFINITE);

        Region shade = new Region();
        shade.setMouseTransparent(true);
        shade.setStyle("-fx-background-color: transparent;");

        spores.setMouseTransparent(true);
        spores.widthProperty().bind(root.widthProperty());
        spores.heightProperty().bind(root.heightProperty());

        quickPlay = menuButton("Quick Play", () -> new GamePlayScreen(screens));
        quickPlay.getStyleClass().add(Theme.PRIMARY_CLASS);
        Button profiles = menuButton("Profiles", () -> new ProfileSelectScreen(screens));
        Button leaderboard = menuButton("Leaderboard", () -> new LeaderboardScreen(screens));
        Button info = menuButton("Info", () -> new InfoScreen(screens));
        Button tutorial = menuButton("How to play", () -> new TutorialScreen(screens));
        Button settings = menuButton("Settings", () -> new SettingsScreen(screens));
        Button exit = new Button("Exit");
        exit.getStyleClass().addAll(Theme.MENU_BUTTON_CLASS, Theme.GHOST_CLASS);
        exit.setMaxWidth(Double.MAX_VALUE);
        decorateMenuButton(exit, "Exit");
        exit.setOnAction(e -> onExit.run());
        wireButtonMotion(exit);
        wireFocusHighlight(exit);
        menuButtons.add(exit);

        VBox navList = new VBox(9, quickPlay, profiles, leaderboard, info, tutorial, settings, exit);
        navList.setAlignment(Pos.CENTER);
        navList.setMaxWidth(290);
        navList.setPrefWidth(290);
        VBox.setMargin(quickPlay, new Insets(0, 0, 4, 0));

        VBox centerColumn = new VBox(22, logo(), navList);
        centerColumn.setAlignment(Pos.CENTER);
        centerColumn.setPadding(new Insets(0, 0, 24, 0));

        // Footer
        Button admin = new Button("Admin");
        admin.getStyleClass().add(Theme.GHOST_CLASS);
        admin.setOnAction(e -> screens.show(new AdminScreen(screens)));
        Label hint = new Label("Arrow keys or Tab to choose  ·  Enter to select");
        hint.getStyleClass().add(Theme.HINT_CLASS);
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox bottom = new HBox(12, hint, gap, admin);
        bottom.setAlignment(Pos.CENTER_LEFT);
        bottom.setPadding(new Insets(0, 28, 16, 28));
        bottom.setMaxHeight(Region.USE_PREF_SIZE);
        StackPane.setAlignment(bottom, Pos.BOTTOM_CENTER);

        root.setOnMouseMoved(e -> {
            double rw = Math.max(1, root.getWidth());
            double rh = Math.max(1, root.getHeight());
            mouseNormX = (e.getSceneX() / rw - 0.5) * 2.0;
            mouseNormY = (e.getSceneY() / rh - 0.5) * 2.0;
        });

        animTimer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                double sec = now / 1e9;
                if (!ClientSettings.shared().reducedMotion()) {
                    parallaxX += (mouseNormX * -10.0 - parallaxX) * 0.08;
                    parallaxY += (mouseNormY * -8.0 - parallaxY) * 0.08;
                    art.setTranslateX(parallaxX);
                    art.setTranslateY(parallaxY);
                }
                drawSpores(sec);
                drawLogo(sec);
            }
        };

        // Corner theme controls: Switch & Lock
        ClientSettings cfg = ClientSettings.shared();
        Button switchBg = new Button("Switch");
        switchBg.getStyleClass().add(Theme.GHOST_CLASS);
        switchBg.setDisable(cfg.isMenuBackgroundLocked());
        switchBg.setOnAction(e -> {
            if (cfg.isMenuBackgroundLocked()) return;
            List<String> bgs = ClientSettings.MENU_BACKGROUNDS;
            int idx = bgs.indexOf(cfg.menuBackground());
            String next = bgs.get((idx + 1) % bgs.size());
            cfg.setMenuBackground(next);
            ClientSettings.saveShared();
            applyBackground(art, next);
        });
        Button lockBg = new Button(cfg.isMenuBackgroundLocked() ? "Unlock" : "Lock");
        lockBg.getStyleClass().add(Theme.GHOST_CLASS);
        lockBg.setOnAction(e -> {
            boolean nextLock = !cfg.isMenuBackgroundLocked();
            cfg.setMenuBackgroundLocked(nextLock);
            ClientSettings.saveShared();
            lockBg.setText(nextLock ? "Unlock" : "Lock");
            switchBg.setDisable(nextLock);
        });
        HBox cornerControls = new HBox(8, switchBg, lockBg);
        cornerControls.setPadding(new Insets(18, 24, 0, 0));
        cornerControls.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        StackPane.setAlignment(cornerControls, Pos.TOP_RIGHT);

        root.getChildren().addAll(art, shade, spores, centerColumn, cornerControls, bottom);
        root.setStyle("-fx-background-color: " + Theme.VOID + ";");
    }

    private void applyBackground(Region art, String filename) {
        URL bg = com.viscera.client.ui.ResourceLoader.url(getClass(), "/backgrounds/" + filename);
        if (bg != null) {
            art.setStyle("-fx-background-image: url('" + bg.toExternalForm()
                    + "'); -fx-background-position: center; -fx-background-size: cover;");
        }
    }

    /** Custom realistic serif typography with subtle viscous arterial blood pooling and gravity drips. */
    private Node logo() {
        logoCanvas.setAccessibleText("Viscera: Hollow Hosts");
        drawLogo(0);
        return logoCanvas;
    }

    private void drawLogo(double seconds) {
        double w = logoCanvas.getWidth(), h = logoCanvas.getHeight();
        GraphicsContext gc = logoCanvas.getGraphicsContext2D();
        gc.clearRect(0, 0, w, h);

        boolean reduced = ClientSettings.shared().reducedMotion();
        double baseY = 58;
        Font titleFont = Font.font("Georgia", FontWeight.BOLD, 56);
        String title = "V I S C E R A";
        javafx.scene.text.Text measure = new javafx.scene.text.Text(title);
        measure.setFont(titleFont);
        double titleWidth = Math.min(w - 16, measure.getLayoutBounds().getWidth());
        double startX = (w - titleWidth) / 2.0;

        // Subtle atmospheric crimson mist behind the centered title
        RadialGradient aura = new RadialGradient(0, 0, w / 2.0, baseY - 14, 210, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(110, 14, 22, 0.28)),
                new Stop(0.6, Color.rgb(38, 12, 24, 0.10)),
                new Stop(1, Color.TRANSPARENT));
        gc.setFill(aura);
        gc.fillRect(0, 0, w, h);

        // Realistic viscous blood drips aligned proportionally to title serifs
        double[] dripFrac = {0.06, 0.30, 0.51, 0.72, 0.90};
        double[] dripPeriod = {7.2, 9.5, 6.4, 8.8, 10.4};
        double[] dripPhase = {0.4, 3.8, 1.9, 5.2, 2.7};
        for (int i = 0; i < dripFrac.length; i++) {
            drawRealisticDrip(gc, startX + titleWidth * dripFrac[i], baseY - 2, seconds, dripPeriod[i], dripPhase[i], reduced);
        }

        // Crisp, weathered bone-ivory metallic title "VISCERA"
        gc.save();
        gc.setFont(titleFont);
        gc.setTextAlign(TextAlignment.LEFT);

        gc.setFill(Color.rgb(8, 3, 6, 0.85));
        gc.fillText(title, startX + 2, baseY + 3);

        gc.setStroke(Color.rgb(92, 12, 18, 0.72));
        gc.setLineWidth(1.3);
        gc.strokeText(title, startX, baseY);

        LinearGradient metallic = new LinearGradient(0, baseY - 46, 0, baseY + 5, false, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.web("#F2ECE8")),
                new Stop(0.52, Color.web("#D4C9CE")),
                new Stop(0.84, Color.web("#8E7B84")),
                new Stop(1.0, Color.web("#5B1A22")));
        gc.setFill(metallic);
        gc.fillText(title, startX, baseY);

        // Tapered hairline divider centered under the title
        LinearGradient lineGrad = new LinearGradient(startX, 0, startX + titleWidth, 0, false, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.rgb(125, 227, 209, 0.0)),
                new Stop(0.2, Color.rgb(125, 227, 209, 0.55)),
                new Stop(0.8, Color.rgb(140, 22, 30, 0.45)),
                new Stop(1.0, Color.rgb(140, 22, 30, 0.0)));
        gc.setStroke(lineGrad);
        gc.setLineWidth(1.0);
        gc.strokeLine(startX, baseY + 14, startX + titleWidth, baseY + 14);

        // Centered wide-tracked subtitle
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setFont(Font.font("Segoe UI", FontWeight.SEMI_BOLD, 15));
        gc.setFill(Color.rgb(8, 10, 14, 0.75));
        gc.fillText("H O L L O W    H O S T S", w / 2.0 + 1, baseY + 37);
        gc.setFill(Color.web("#A8D5CF"));
        gc.fillText("H O L L O W    H O S T S", w / 2.0, baseY + 36);
        gc.restore();
    }

    private static void drawRealisticDrip(GraphicsContext gc, double x, double originY, double seconds,
                                          double period, double phase, boolean reducedMotion) {
        double cycle = reducedMotion ? 0.25 : ((seconds + phase) % period) / period;
        LinearGradient arterial = new LinearGradient(x - 3, originY, x + 3, originY + 34, false, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.rgb(72, 6, 10, 0.92)),
                new Stop(0.65, Color.rgb(112, 11, 16, 0.95)),
                new Stop(1.0, Color.rgb(42, 3, 6, 0.96)));

        gc.save();
        gc.setFill(arterial);

        double swell = cycle < 0.65 ? cycle / 0.65 : Math.max(0.15, 1.0 - (cycle - 0.65) / 0.15);
        double neckLen = 4.0 + 13.0 * Math.pow(swell, 1.6);
        double bulbR = 1.4 + 1.5 * swell;

        gc.beginPath();
        gc.moveTo(x - 4.2, originY);
        gc.bezierCurveTo(x - 1.8, originY + 2, x - bulbR, originY + neckLen - 2, x, originY + neckLen + bulbR);
        gc.bezierCurveTo(x + bulbR, originY + neckLen - 2, x + 1.8, originY + 2, x + 4.2, originY);
        gc.closePath();
        gc.fill();

        gc.setFill(Color.rgb(255, 205, 205, 0.34 * swell));
        gc.fillOval(x - bulbR * 0.45, originY + neckLen - bulbR * 0.6, bulbR * 0.55, bulbR * 0.9);

        if (!reducedMotion && cycle >= 0.65) {
            double t = (cycle - 0.65) / 0.35;
            double dropY = originY + neckLen + 2 + 58.0 * t * t;
            double alpha = t > 0.72 ? (1.0 - t) / 0.28 : 1.0;
            double rx = 1.65 - 0.35 * t;
            double ry = 2.6 + 1.4 * t;

            gc.setGlobalAlpha(alpha);
            gc.setFill(Color.rgb(96, 9, 14, 0.95));
            gc.beginPath();
            gc.moveTo(x, dropY - ry * 1.4);
            gc.bezierCurveTo(x - rx * 1.1, dropY, x - rx, dropY + ry, x, dropY + ry);
            gc.bezierCurveTo(x + rx, dropY + ry, x + rx * 1.1, dropY, x, dropY - ry * 1.4);
            gc.closePath();
            gc.fill();

            gc.setFill(Color.rgb(255, 215, 215, 0.42 * alpha));
            gc.fillOval(x - rx * 0.45, dropY - ry * 0.1, rx * 0.5, ry * 0.7);
        }
        gc.restore();
    }

    private Button menuButton(String text, Supplier<Screen> target) {
        Button button = new Button(text);
        button.getStyleClass().add(Theme.MENU_BUTTON_CLASS);
        button.setMaxWidth(Double.MAX_VALUE);
        decorateMenuButton(button, text);
        button.setOnAction(e -> screens.show(target.get()));
        wireButtonMotion(button);
        wireFocusHighlight(button);
        menuButtons.add(button);
        return button;
    }

    private void wireFocusHighlight(Button button) {
        button.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            if (isFocused) {
                for (Button b : menuButtons) {
                    b.getStyleClass().remove(Theme.PRIMARY_CLASS);
                }
                if (!button.getStyleClass().contains(Theme.PRIMARY_CLASS)) {
                    button.getStyleClass().add(Theme.PRIMARY_CLASS);
                }
            }
        });
    }

    private void decorateMenuButton(Button button, String text) {
        javafx.scene.shape.Polygon left = diamond();
        javafx.scene.shape.Polygon right = diamond();
        left.setOpacity(0);
        right.setOpacity(0);
        Label label = new Label(text.toUpperCase(java.util.Locale.ROOT));
        label.setStyle("-fx-font-size: 14.5px; -fx-font-weight: bold; -fx-text-fill: inherit;");
        HBox row = new HBox(12, left, label, right);
        row.setAlignment(Pos.CENTER);
        button.setGraphic(row);
        button.setContentDisplay(javafx.scene.control.ContentDisplay.GRAPHIC_ONLY);
        button.setText(text);
        button.setUserData(new javafx.scene.shape.Polygon[]{left, right});
    }

    private static javafx.scene.shape.Polygon diamond() {
        javafx.scene.shape.Polygon d = new javafx.scene.shape.Polygon(0, -4, 4, 0, 0, 4, -4, 0);
        d.setFill(Color.web("#E5C878"));
        return d;
    }

    private void wireButtonMotion(Button button) {
        button.hoverProperty().addListener((obs, was, hovering) -> animateButton(button, hovering || button.isFocused()));
        button.focusedProperty().addListener((obs, was, focused) -> animateButton(button, focused || button.isHover()));
    }

    private void animateButton(Button button, boolean active) {
        if (button.getUserData() instanceof javafx.scene.shape.Polygon[] diamonds) {
            for (javafx.scene.shape.Polygon d : diamonds) {
                if (ClientSettings.shared().reducedMotion()) {
                    d.setOpacity(active ? 1 : 0);
                } else {
                    FadeTransition ft = new FadeTransition(Duration.millis(120), d);
                    ft.setToValue(active ? 1.0 : 0.0);
                    ft.play();
                }
            }
        }
        if (ClientSettings.shared().reducedMotion()) {
            button.setScaleX(1);
            button.setScaleY(1);
            return;
        }
        ScaleTransition scale = new ScaleTransition(Duration.millis(120), button);
        scale.setToX(active ? 1.03 : 1.0);
        scale.setToY(active ? 1.03 : 1.0);
        scale.play();
    }

    private void drawSpores(double seconds) {
        double w = spores.getWidth(), h = spores.getHeight();
        if (w <= 0 || h <= 0) return;
        GraphicsContext gc = spores.getGraphicsContext2D();
        gc.clearRect(0, 0, w, h);
        if (ClientSettings.shared().reducedMotion()) return;

        // Soft drifting background mist wisps
        double driftX1 = w * (0.30 + 0.08 * Math.sin(seconds * 0.14));
        double driftY1 = h * (0.78 + 0.04 * Math.cos(seconds * 0.18));
        gc.setFill(new RadialGradient(0, 0, driftX1, driftY1, w * 0.42, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(92, 16, 36, 0.16)),
                new Stop(1, Color.TRANSPARENT)));
        gc.fillRect(0, 0, w, h);

        double driftX2 = w * (0.72 + 0.07 * Math.cos(seconds * 0.12));
        double driftY2 = h * (0.35 + 0.05 * Math.sin(seconds * 0.16));
        gc.setFill(new RadialGradient(0, 0, driftX2, driftY2, w * 0.38, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(55, 115, 118, 0.11)),
                new Stop(1, Color.TRANSPARENT)));
        gc.fillRect(0, 0, w, h);

        for (int i = 0; i < 32; i++) {
            double sx = ((i * 197 + 31) % 100) / 100.0;
            double sy = ((i * 293 + 71) % 100) / 100.0;
            double speed = 0.010 + (i % 5) * 0.004;
            double px = ((sx + seconds * speed * (i % 2 == 0 ? 0.45 : -0.35)) % 1.0 + 1.0) % 1.0 * w;
            double py = ((sy - seconds * speed) % 1.0 + 1.0) % 1.0 * h;
            double alpha = 0.11 + 0.10 * Math.sin(seconds * 1.4 + i);
            boolean bokeh = i % 6 == 0;
            if (bokeh) {
                double r = 7.0 + (i % 3) * 3.0;
                gc.setFill(i % 12 == 0 ? Color.rgb(185, 42, 52, alpha * 0.35) : Color.rgb(125, 227, 209, alpha * 0.30));
                gc.fillOval(px - r, py - r, r * 2, r * 2);
            } else {
                gc.setFill(i % 4 == 0 ? Color.rgb(231, 217, 107, alpha) : Color.rgb(125, 227, 209, alpha));
                double r = 1.6 + (i % 3) * 0.7;
                gc.fillOval(px, py, r, r);
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Parent root() {
        return root;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void onShow() {
        Theme.applyButtonTheme(root.getScene(), ClientSettings.shared().buttonTheme());
        quickPlay.requestFocus();
        boolean reduced = ClientSettings.shared().reducedMotion();
        if (!reduced) {
            if (bgBreath != null) bgBreath.play();
            for (int i = 0; i < menuButtons.size(); i++) {
                Button b = menuButtons.get(i);
                b.setOpacity(0);
                b.setTranslateY(10);
                FadeTransition fade = new FadeTransition(Duration.millis(200), b);
                fade.setToValue(1);
                TranslateTransition slide = new TranslateTransition(Duration.millis(200), b);
                slide.setToY(0);
                ParallelTransition pt = new ParallelTransition(fade, slide);
                pt.setDelay(Duration.millis(i * 40L));
                pt.play();
            }
        } else {
            for (Button b : menuButtons) {
                b.setOpacity(1);
                b.setTranslateY(0);
            }
        }
        if (animTimer != null) {
            animTimer.start();
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void onHide() {
        if (animTimer != null) animTimer.stop();
        if (bgBreath != null) bgBreath.stop();
    }
}
