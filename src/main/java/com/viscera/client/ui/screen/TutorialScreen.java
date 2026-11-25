package com.viscera.client.ui.screen;

import com.viscera.client.ui.Theme;
import com.viscera.client.ui.component.Page;
import com.viscera.client.ui.state.ClientSettings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/**
 * Explains the rules one page at a time, each page with a picture from the art pack. Left/Right
 * arrows or the buttons turn the pages, Esc goes back to the menu.
 */
public final class TutorialScreen implements Screen {

    /** A picture for each page, in page order, from the art pack. */
    static final List<String> PICTURES = List.of(
            "/characters/parasite/idle/idle_00.png",
            "/characters/hosts/guard/idle/idle_00.png",
            "/effects/echo_pulse/echo_pulse_04.png",
            "/effects/lie_caught/lie_caught_02.png",
            "/characters/parasite/possess/possess_06.png",
            "/characters/enemies/crawler/telegraph/telegraph_05.png",
            "/hud-and-ui/hud-and-ui_d-pad-4-arrows-skip.png",
            "/items/relics/relic_4.png");

    private final Page root;
    private final Label step = new Label();
    private final Label pageTitle = new Label();
    private final Label body = new Label();
    private final ImageView picture = new ImageView();
    private final HBox dots = new HBox(8);
    private final Button previous = new Button("Previous");
    private final Button next = Page.primary("Next");
    private final List<TutorialPages.Page> pages;
    private final List<Circle> dotShapes = new ArrayList<>();
    private int index;

    /**
     * Creates the screen.
     *
     * @param screens manager used to navigate
     */
    public TutorialScreen(ScreenManager screens) {
        this.pages = TutorialPages.pages(ClientSettings.shared().keys());
        root = new Page("Learn", "How to play", "Eight short pages. Use the arrow keys to turn them.",
                screens::back);

        pageTitle.setStyle("-fx-font-size: 26px; -fx-font-weight: bold;");
        pageTitle.setWrapText(true);
        body.setWrapText(true);
        body.setStyle("-fx-font-size: 17px; -fx-line-spacing: 5px;");
        body.getStyleClass().add(Theme.DIM_CLASS);

        picture.setPreserveRatio(true);
        picture.setFitWidth(160);
        picture.setFitHeight(160);
        picture.setSmooth(true);
        StackPane frame = new StackPane(picture);
        frame.setMinSize(220, 220);
        frame.setMaxSize(220, 220);
        frame.setStyle("-fx-background-color: radial-gradient(center 50% 50%, radius 60%, #2A2131, "
                + Theme.SURFACE + "); -fx-background-radius: 16px;");

        step.getStyleClass().add(Theme.EYEBROW_CLASS);
        VBox words = new VBox(10, step, pageTitle, body);
        HBox.setHgrow(words, Priority.ALWAYS);
        HBox content = new HBox(32, frame, words);
        content.setAlignment(Pos.TOP_LEFT);
        VBox card = Page.card(0, content);
        card.setPadding(new Insets(32));
        card.setMaxHeight(Region.USE_PREF_SIZE);

        for (int i = 0; i < pages.size(); i++) {
            Circle dot = new Circle(4.5);
            final int page = i;
            dot.setOnMouseClicked(e -> show(page));
            dot.setStyle("-fx-cursor: hand;");
            dotShapes.add(dot);
            dots.getChildren().add(dot);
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
        next.setMinWidth(120);
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox nav = new HBox(12, dots, gap, previous, next);
        nav.setAlignment(Pos.CENTER_LEFT);

        VBox stack = new VBox(18, card, nav);
        root.body(stack).footer(Page.hint("Left and Right arrows turn the page  ·  Esc returns to the menu"));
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

    private void show(int page) {
        if (page < 0 || page >= pages.size()) {
            return;
        }
        index = page;
        TutorialPages.Page p = pages.get(page);
        step.setText("STEP " + (page + 1) + " OF " + pages.size());
        pageTitle.setText(p.title());
        body.setText(p.body());
        picture.setImage(load(page < PICTURES.size() ? PICTURES.get(page) : null));
        for (int i = 0; i < dotShapes.size(); i++) {
            dotShapes.get(i).setFill(javafx.scene.paint.Color.web(i == page ? Theme.PARASITE
                    : i < page ? Theme.TEXT_MUTED : Theme.BORDER));
        }
        previous.setDisable(page == 0);
        next.setText(page == pages.size() - 1 ? "Done" : "Next");
        root.setAccessibleText("Tutorial page " + (page + 1) + " of " + pages.size() + ": " + p.title());
    }

    /** Loads a picture cropped to what is visible in it, since character frames sit small in a
     * large empty canvas. */
    private static Image load(String path) {
        URL url = path == null ? null : TutorialScreen.class.getResource(path);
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
    }
}
