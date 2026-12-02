package com.viscera.client.ui.screen;

import com.viscera.client.ui.Theme;
import com.viscera.client.ui.component.Page;
import com.viscera.client.ui.input.GameAction;
import com.viscera.client.ui.input.KeyBindingConfig;
import com.viscera.client.ui.state.ClientSettings;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/**
 * Explains the rules one page at a time, each page with an illustration,
 * animated transitions, keycap controls grid on the Controls step, and a
 * direct Play Now launch on the final page.
 */
public final class TutorialScreen implements Screen {

    /** A picture for each page, in page order, from the art pack. */
    static final List<String> PICTURES = List.of(
            "/character/parasite/idle/idle_01.png",
            "/character/hosts/guard/idle/idle_01.png",
            "/effects/echo_pulse/echo_pulse_01.png",
            "/effects/caught_lies/caught_lies_01.png",
            "/character/parasite/possess/possess_01.png",
            "/character/enemies/crawler/attack/attack_04.png",
            "/character/hosts/miner/ability/ability_05.png",
            "/character/enemies/boss_warden/idle/idle_01.png");

    private final ScreenManager screens;
    private final Page root;
    private final Label step = new Label();
    private final Label pageTitle = new Label();
    private final Label body = new Label();
    private final VBox controlsGrid = new VBox(10);
    private final ImageView picture = new ImageView();
    private final HBox dots = new HBox(8);
    private final Button previous = new Button("Previous");
    private final Button next = Page.primary("Next");
    private final Button playNow = new Button("Play Now");
    private final List<TutorialPages.Page> pages;
    private final List<Rectangle> pillShapes = new ArrayList<>();
    private final VBox words;
    private final StackPane frame;
    private final TranslateTransition floatAnim;
    private int index;

    /**
     * Creates the screen.
     *
     * @param screens manager used to navigate
     */
    public TutorialScreen(ScreenManager screens) {
        this.screens = screens;
        KeyBindingConfig keys = ClientSettings.shared().keys();
        this.pages = TutorialPages.pages(keys);
        root = new Page("Learn", "How to play", "Eight short pages. Use the arrow keys to turn them.",
                screens::back);

        pageTitle.setStyle("-fx-font-size: 26px; -fx-font-weight: bold;");
        pageTitle.setWrapText(true);
        body.setWrapText(true);
        body.setStyle("-fx-font-size: 16.5px; -fx-line-spacing: 5px;");
        body.getStyleClass().add(Theme.DIM_CLASS);

        buildControlsGrid(keys);
        controlsGrid.setVisible(false);
        controlsGrid.setManaged(false);

        picture.setPreserveRatio(true);
        picture.setFitWidth(172);
        picture.setFitHeight(172);
        picture.setSmooth(true);
        picture.setEffect(new DropShadow(20, Color.rgb(125, 227, 209, 0.25)));
        floatAnim = new TranslateTransition(Duration.seconds(2.4), picture);
        floatAnim.setFromY(0);
        floatAnim.setToY(-5);
        floatAnim.setAutoReverse(true);
        floatAnim.setCycleCount(Animation.INDEFINITE);

        frame = new StackPane(picture);
        frame.setMinSize(238, 238);
        frame.setMaxSize(238, 238);
        frame.setStyle("-fx-background-color: radial-gradient(center 50% 50%, radius 65%, rgba(125, 227, 209, 0.16), "
                + Theme.SURFACE + "); -fx-background-radius: 10px;"
                + " -fx-border-color: rgba(255, 255, 255, 0.10); -fx-border-radius: 10px;");

        step.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: " + Theme.SHIMMER + ";"
                + " -fx-background-color: rgba(125, 227, 209, 0.10); -fx-background-radius: 4px;"
                + " -fx-padding: 3px 9px;");
        words = new VBox(12, step, pageTitle, body, controlsGrid);
        words.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(words, Priority.ALWAYS);
        HBox content = new HBox(34, frame, words);
        content.setAlignment(Pos.CENTER_LEFT);
        VBox card = Page.card(0, content);
        card.setPadding(new Insets(36));
        card.setMinHeight(310);
        card.setMaxHeight(Region.USE_PREF_SIZE);

        for (int i = 0; i < pages.size(); i++) {
            Rectangle pill = new Rectangle(8, 6);
            pill.setArcWidth(6);
            pill.setArcHeight(6);
            final int page = i;
            pill.setOnMouseClicked(e -> show(page));
            pill.setStyle("-fx-cursor: hand;");
            pillShapes.add(pill);
            dots.getChildren().add(pill);
        }
        dots.setAlignment(Pos.CENTER_LEFT);

        previous.setOnAction(e -> show(index - 1));
        next.setOnAction(e -> {
            if (index == pages.size() - 1) {
                screens.back();
            } else {
                show(index + 1);
            }
        });
        next.setMinWidth(115);

        playNow.getStyleClass().add(Theme.PRIMARY_CLASS);
        playNow.setMinWidth(120);
        playNow.setOnAction(e -> screens.show(new GamePlayScreen(screens)));
        playNow.setVisible(false);
        playNow.setManaged(false);

        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox nav = new HBox(10, dots, gap, previous, next, playNow);
        nav.setAlignment(Pos.CENTER_LEFT);

        VBox stack = new VBox(20, card, nav);
        stack.setMaxWidth(940);
        stack.setMaxHeight(Region.USE_PREF_SIZE);
        StackPane centerWrap = new StackPane(stack);
        centerWrap.setAlignment(Pos.CENTER);
        root.body(centerWrap).footer(Page.hint("Left and Right arrows turn the page  ·  Esc returns to the menu"));
        root.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.RIGHT) {
                show(index + 1);
                e.consume();
            } else if (e.getCode() == KeyCode.LEFT) {
                show(index - 1);
                e.consume();
            }
        });
        show(0);
    }

    private void buildControlsGrid(KeyBindingConfig keys) {
        GridPane grid = new GridPane();
        grid.setHgap(20);
        grid.setVgap(8);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(50);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(50);
        grid.getColumnConstraints().addAll(c1, c2);

        String moveKeys = keys.describe(GameAction.MOVE_UP) + " · "
                + keys.describe(GameAction.MOVE_LEFT) + " · "
                + keys.describe(GameAction.MOVE_DOWN) + " · "
                + keys.describe(GameAction.MOVE_RIGHT);
        grid.add(keyRow(moveKeys, "Move / Possess"), 0, 0, 2, 1);
        grid.add(keyRow(keys.describe(GameAction.ATTACK), "Attack enemy"), 0, 1);
        grid.add(keyRow(keys.describe(GameAction.ABILITY), "Host ability"), 1, 1);
        grid.add(keyRow(keys.describe(GameAction.RECALL), "Recall true map"), 0, 2);
        grid.add(keyRow(keys.describe(GameAction.EJECT), "Eject host"), 1, 2);
        grid.add(keyRow(keys.describe(GameAction.SKIP), "Skip turn"), 0, 3);
        grid.add(keyRow("Esc", "Pause / Back"), 1, 3);

        Label mouseHint = Page.hint("Mouse: click an adjacent tile to move, click an enemy to attack, or use the D-pad.");
        mouseHint.setWrapText(true);
        controlsGrid.getChildren().setAll(grid, mouseHint);
    }

    private static HBox keyRow(String keyText, String actionText) {
        Label key = new Label(keyText);
        key.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: " + Theme.PARASITE + ";"
                + " -fx-background-color: rgba(231, 217, 107, 0.10); -fx-background-radius: 5px;"
                + " -fx-border-color: rgba(231, 217, 107, 0.28); -fx-border-radius: 5px; -fx-padding: 3px 8px;");
        key.setMinWidth(Region.USE_PREF_SIZE);
        Label desc = new Label(actionText);
        desc.setMinWidth(Region.USE_PREF_SIZE);
        desc.setStyle("-fx-font-size: 13.5px; -fx-text-fill: " + Theme.TEXT + ";");
        HBox row = new HBox(10, key, desc);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void show(int page) {
        if (page < 0 || page >= pages.size()) {
            return;
        }
        int direction = page >= index ? 1 : -1;
        boolean initial = index == page;
        index = page;
        TutorialPages.Page p = pages.get(page);
        step.setText("STEP " + (page + 1) + " OF " + pages.size());
        pageTitle.setText(p.title());

        boolean isControls = "Controls".equals(p.title());
        body.setVisible(!isControls);
        body.setManaged(!isControls);
        controlsGrid.setVisible(isControls);
        controlsGrid.setManaged(isControls);
        if (!isControls) {
            body.setText(p.body());
        }

        picture.setImage(load(page < PICTURES.size() ? PICTURES.get(page) : null));
        for (int i = 0; i < pillShapes.size(); i++) {
            Rectangle pill = pillShapes.get(i);
            boolean active = i == page;
            pill.setWidth(active ? 22 : 8);
            pill.setFill(Color.web(active ? Theme.PARASITE : i < page ? Theme.TEXT_MUTED : Theme.BORDER));
        }

        boolean last = page == pages.size() - 1;
        previous.setDisable(page == 0);
        next.setText(last ? "Back to menu" : "Next");
        if (last) {
            next.getStyleClass().remove(Theme.PRIMARY_CLASS);
        } else if (!next.getStyleClass().contains(Theme.PRIMARY_CLASS)) {
            next.getStyleClass().add(Theme.PRIMARY_CLASS);
        }
        playNow.setVisible(last);
        playNow.setManaged(last);

        root.setAccessibleText("Tutorial page " + (page + 1) + " of " + pages.size() + ": " + p.title());

        if (!initial && !ClientSettings.shared().reducedMotion()) {
            words.setOpacity(0);
            words.setTranslateX(14 * direction);
            FadeTransition wFade = new FadeTransition(Duration.millis(180), words);
            wFade.setToValue(1);
            TranslateTransition wSlide = new TranslateTransition(Duration.millis(180), words);
            wSlide.setToX(0);

            frame.setOpacity(0.5);
            FadeTransition fFade = new FadeTransition(Duration.millis(180), frame);
            fFade.setToValue(1);

            new ParallelTransition(wFade, wSlide, fFade).play();
        }
    }

    /** Loads a picture cropped to what is visible in it, since character frames sit small in a
     * large empty canvas. */
    private static Image load(String path) {
        URL url = com.viscera.client.ui.ResourceLoader.url(TutorialScreen.class, path);
        if (url == null) {
            return null;
        }
        Image image = new Image(url.toExternalForm());
        int w = (int) image.getWidth(), h = (int) image.getHeight();
        if (image.isError() || w == 0 || h == 0) {
            return image;
        }
        javafx.scene.image.PixelReader pixels = image.getPixelReader();
        int minX = w, minY = h, maxX = -1, maxY = -1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if ((pixels.getArgb(x, y) >>> 24) > 24) {
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                    minY = Math.min(minY, y);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        if (maxX < 0) {
            return image;
        }
        return new javafx.scene.image.WritableImage(pixels, minX, minY, maxX - minX + 1, maxY - minY + 1);
    }

    @Override
    public Parent root() {
        return root;
    }

    @Override
    public String title() {
        return "Viscera | How to play";
    }

    @Override
    public void onShow() {
        next.requestFocus();
        if (!ClientSettings.shared().reducedMotion()) {
            floatAnim.play();
        }
    }

    @Override
    public void onHide() {
        floatAnim.stop();
    }
}
