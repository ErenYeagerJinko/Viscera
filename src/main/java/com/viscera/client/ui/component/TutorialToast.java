package com.viscera.client.ui.component;

import com.viscera.client.ui.Theme;
import com.viscera.client.ui.render.GameArt;
import com.viscera.client.ui.screen.InGameTutorial;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

import java.util.EnumMap;
import java.util.Map;

/**
 * Styled floating guide card shown in the top-right of the map viewport during
 * gameplay. Features sequential tip numbering, a colour-coded accent bar,
 * a visual sprite thumbnail for instant recognition, optional keybind chip,
 * and responsive non-focus-stealing buttons.
 */
public final class TutorialToast extends VBox {

    private static final String GOT_IT_IDLE = "-fx-font-size: 11.5px; -fx-font-weight: bold; -fx-padding: 4px 12px;"
            + " -fx-background-color: rgba(255, 255, 255, 0.08); -fx-text-fill: " + Theme.TEXT + ";"
            + " -fx-border-color: rgba(255, 255, 255, 0.16); -fx-border-radius: 6px;"
            + " -fx-background-radius: 6px; -fx-cursor: hand;";
    private static final String GOT_IT_HOVER = "-fx-font-size: 11.5px; -fx-font-weight: bold; -fx-padding: 4px 12px;"
            + " -fx-background-color: rgba(255, 255, 255, 0.16); -fx-text-fill: #FFFFFF;"
            + " -fx-border-color: " + Theme.PARASITE + "; -fx-border-radius: 6px;"
            + " -fx-background-radius: 6px; -fx-cursor: hand;";

    private final Circle dot = new Circle(4);
    private final Label tag = new Label();
    private final Label stepCounter = new Label();
    private final ImageView thumb = new ImageView();
    private final StackPane thumbBox = new StackPane(thumb);
    private final Label title = new Label();
    private final Label body = new Label();
    private final Label keyChip = new Label();
    private final Button close = new Button("Got it");
    private final Button hideAll = new Button("Hide guide");
    private final Map<GameArt, Image> thumbCache = new EnumMap<>(GameArt.class);
    private String shownKey;

    /**
     * Builds the tutorial toast card.
     *
     * @param onDismiss    called when the player clicks "Got it"
     * @param onDisableAll called when the player clicks "Hide guide"
     */
    public TutorialToast(Runnable onDismiss, Runnable onDisableAll) {
        super(0);
        setMaxWidth(335);
        setMinWidth(285);
        setMaxHeight(Region.USE_PREF_SIZE);
        setVisible(false);
        setManaged(false);
        setPickOnBounds(true);

        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(9, 13, 8, 12));
        header.setStyle("-fx-background-color: rgba(255, 255, 255, 0.04); -fx-background-radius: 9px 9px 0 0;");

        tag.setText("GUIDE");
        stepCounter.setStyle("-fx-font-size: 11px; -fx-text-fill: " + Theme.TEXT_MUTED + "; -fx-font-weight: bold;");

        Region headerGap = new Region();
        HBox.setHgrow(headerGap, Priority.ALWAYS);
        header.getChildren().addAll(dot, tag, headerGap, stepCounter);

        thumb.setPreserveRatio(true);
        thumb.setFitWidth(28);
        thumb.setFitHeight(28);
        thumb.setSmooth(true);
        thumbBox.setMinSize(38, 38);
        thumbBox.setMaxSize(38, 38);
        thumbBox.setStyle("-fx-background-color: rgba(255, 255, 255, 0.05); -fx-background-radius: 8px;"
                + " -fx-border-color: rgba(255, 255, 255, 0.10); -fx-border-radius: 8px;");

        title.setStyle("-fx-font-size: 14.5px; -fx-font-weight: bold; -fx-text-fill: " + Theme.TEXT + ";");
        title.setWrapText(true);
        HBox titleRow = new HBox(10, thumbBox, title);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        body.setStyle("-fx-font-size: 12.5px; -fx-text-fill: " + Theme.TEXT_DIM + "; -fx-line-spacing: 2px;");
        body.setWrapText(true);

        keyChip.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: " + Theme.PARASITE + ";"
                + " -fx-background-color: rgba(231, 217, 107, 0.10); -fx-background-radius: 5px;"
                + " -fx-border-color: rgba(231, 217, 107, 0.25); -fx-border-radius: 5px; -fx-padding: 3px 8px;");
        keyChip.setVisible(false);
        keyChip.setManaged(false);

        VBox content = new VBox(8, titleRow, body, keyChip);
        content.setPadding(new Insets(10, 14, 12, 14));

        hideAll.getStyleClass().add(Theme.GHOST_CLASS);
        hideAll.setStyle("-fx-font-size: 11px; -fx-padding: 4px 8px; -fx-text-fill: " + Theme.TEXT_MUTED + ";");
        hideAll.setFocusTraversable(false);
        hideAll.setOnAction(e -> onDisableAll.run());

        close.setFocusTraversable(false);
        close.setStyle(GOT_IT_IDLE);
        close.hoverProperty().addListener((o, a, hovering) -> close.setStyle(hovering ? GOT_IT_HOVER : GOT_IT_IDLE));
        close.setOnAction(e -> onDismiss.run());

        Region footerGap = new Region();
        HBox.setHgrow(footerGap, Priority.ALWAYS);
        HBox footer = new HBox(8, hideAll, footerGap, close);
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.setPadding(new Insets(7, 12, 8, 10));

        getChildren().addAll(header, divider(), content, divider(), footer);
    }

    /**
     * Displays or updates the toast with a tip.
     *
     * @param tip           the tutorial tip to display
     * @param reducedMotion true to skip slide/fade animation
     */
    public void showTip(InGameTutorial.Tip tip, boolean reducedMotion) {
        String key = tip.step() + "|" + tip.number() + "|" + tip.title();
        if (key.equals(shownKey) && isVisible()) {
            return;
        }
        shownKey = key;

        String accent = accentFor(tip.step());
        setStyle("-fx-background-color: rgba(16, 13, 22, 0.94); -fx-background-radius: 10px;"
                + " -fx-border-color: rgba(255, 255, 255, 0.10) rgba(255, 255, 255, 0.10)"
                + " rgba(255, 255, 255, 0.10) " + accent + ";"
                + " -fx-border-width: 1px 1px 1px 4px; -fx-border-radius: 10px;"
                + " -fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.65), 22, 0.22, 0, 6);");

        dot.setFill(Color.web(accent));
        tag.setStyle("-fx-font-size: 10.5px; -fx-font-weight: bold; -fx-text-fill: " + accent + ";");
        stepCounter.setText("TIP " + tip.number());

        Image icon = loadThumb(artFor(tip.step()));
        thumb.setImage(icon);
        thumbBox.setVisible(icon != null);
        thumbBox.setManaged(icon != null);

        title.setText(tip.title());
        body.setText(tip.body());
        if (tip.keyHint() != null && !tip.keyHint().isBlank()) {
            keyChip.setText(tip.keyHint());
            keyChip.setVisible(true);
            keyChip.setManaged(true);
        } else {
            keyChip.setVisible(false);
            keyChip.setManaged(false);
        }

        setManaged(true);
        setVisible(true);

        if (!reducedMotion) {
            setOpacity(0);
            setTranslateX(16);
            FadeTransition fade = new FadeTransition(Duration.millis(200), this);
            fade.setToValue(1);
            TranslateTransition slide = new TranslateTransition(Duration.millis(200), this);
            slide.setToX(0);
            new ParallelTransition(fade, slide).play();
        } else {
            setOpacity(1);
            setTranslateX(0);
        }
    }

    /** Hides the toast immediately. */
    public void hideTip() {
        shownKey = null;
        setVisible(false);
        setManaged(false);
    }

    private Image loadThumb(GameArt art) {
        try {
            return thumbCache.computeIfAbsent(art, GameArt::load);
        } catch (IllegalStateException ex) {
            return null;
        }
    }

    private static GameArt artFor(InGameTutorial.Step step) {
        return switch (step) {
            case SECTION_PREVIEW -> GameArt.EXIT;
            case HOSTLESS_START -> GameArt.GUARD;
            case FIRST_HOST -> GameArt.PARASITE;
            case ENEMY_TELEGRAPH -> GameArt.CRAWLER_TELEGRAPH;
            case ABILITY_READY -> GameArt.SCOUT;
            case LIE_CAUGHT -> GameArt.CAUTION;
            case SWAP_HOST -> GameArt.MEDIC;
        };
    }

    private static Region divider() {
        Region line = new Region();
        line.setPrefHeight(1);
        line.setMaxWidth(Double.MAX_VALUE);
        line.setStyle("-fx-background-color: rgba(255, 255, 255, 0.07);");
        return line;
    }

    private static String accentFor(InGameTutorial.Step step) {
        return switch (step) {
            case HOSTLESS_START, ENEMY_TELEGRAPH -> Theme.DANGER;
            case SWAP_HOST, ABILITY_READY -> Theme.PARASITE;
            default -> Theme.SHIMMER;
        };
    }
}
