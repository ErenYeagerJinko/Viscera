package com.viscera.client.ui.component;

import com.viscera.client.ui.Theme;
import com.viscera.client.ui.state.ClientSettings;
import com.viscera.client.ui.state.RunRecords.Relic;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Asks the player to pick 1 of the relics offered after a floor. Each relic is a framed card
 * with its icon from the items pack; the frame turns gold under the mouse or keyboard focus and
 * shows the "chosen" frame when picked. Number keys 1 to 3, the arrow keys with Enter, or a
 * click all pick. The cards rise in one after another unless motion is reduced.
 */
public final class RelicChoiceDialog extends Dialog<Relic> {

    /** Icon file for each relic, from the items pack. */
    private static final Map<String, String> ICONS = Map.of(
            "VIRAL_SYMBIOSIS", "relic_1", "CHRONO_ANCHOR", "relic_2", "PHANTOM_STRIDE", "relic_3",
            "SENSORY_WEB", "relic_4", "IRON_PLATING", "relic_5", "LIE_DETECTOR_OPTIC", "relic_6");
    private static final double CARD_ICON = 96;
    private static final double CARD_WIDTH = 180;
    private static final double CARD_HEIGHT = 300;
    private static final Duration CARD_DELAY = Duration.millis(90);
    private static final Duration CARD_RISE = Duration.millis(260);
    private static final Duration CHOSEN_HOLD = Duration.millis(260);

    private final boolean reducedMotion = ClientSettings.shared().reducedMotion();
    private final List<ImageView> frames = new ArrayList<>();
    private boolean chosen;

    /**
     * Builds the dialog.
     *
     * @param floor  floor that was just cleared
     * @param offers relics to choose from, usually three
     */
    public RelicChoiceDialog(int floor, List<Relic> offers) {
        setTitle("Choose a relic");
        setHeaderText(null);
        Label heading = new Label("Floor " + floor + " cleared. Take one relic:");
        heading.getStyleClass().add(Theme.SUBTITLE_CLASS);

        HBox cards = new HBox(16);
        cards.setAlignment(Pos.CENTER);
        cards.setFillHeight(false);
        List<Button> buttons = new ArrayList<>();
        for (int i = 0; i < offers.size(); i++) {
            Button card = card(i, offers.get(i));
            buttons.add(card);
            cards.getChildren().add(card);
        }
        Label hint = new Label("Press 1 to " + offers.size() + ", use the arrow keys and Enter, or click a relic.");
        hint.getStyleClass().add(Theme.HINT_CLASS);

        VBox content = new VBox(14, heading, cards, hint);
        content.setPadding(new Insets(10));
        content.setAlignment(Pos.TOP_CENTER);
        getDialogPane().setContent(content);
        getDialogPane().getStylesheets().add(Theme.stylesheet());
        getDialogPane().setPrefWidth(Math.max(460, offers.size() * (CARD_WIDTH + 16) + 60));
        // a hidden cancel button lets the window's close button work; closing skips the relic
        getDialogPane().getButtonTypes().add(ButtonType.CANCEL);
        getDialogPane().lookupButton(ButtonType.CANCEL).setVisible(false);
        getDialogPane().addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            int n = numberOf(e.getCode());
            if (n >= 1 && n <= offers.size()) {
                choose(n - 1, offers.get(n - 1));
                e.consume();
            } else if (e.getCode() == KeyCode.LEFT || e.getCode() == KeyCode.RIGHT) {
                int at = buttons.indexOf(getDialogPane().getScene().getFocusOwner());
                int next = Math.floorMod((at < 0 ? 0 : at) + (e.getCode() == KeyCode.RIGHT ? 1 : -1), buttons.size());
                buttons.get(next).requestFocus();
                e.consume();
            }
        });
        setResultConverter(button -> null);
        setOnShown(e -> {
            if (!buttons.isEmpty()) {
                buttons.get(0).requestFocus();
            }
            enter(buttons);
        });
    }

    /**
     * The items-pack icon for a relic.
     *
     * @param relicId the relic's id
     * @return a resource path such as {@code /items/relics/relic_1.png}, or null when it has none
     */
    public static String iconPath(String relicId) {
        String name = ICONS.get(relicId);
        return name == null ? null : "/items/relics/" + name + ".png";
    }

    /**
     * The relic's icon, or null when the art pack isn't installed.
     *
     * @param relicId the relic's id
     * @return the image, or null
     */
    public static Image icon(String relicId) {
        return load(iconPath(relicId));
    }

    private Button card(int index, Relic relic) {
        ImageView frame = new ImageView(load("/items/relic_frames/frame_default.png"));
        frame.setFitWidth(CARD_ICON + 34);
        frame.setPreserveRatio(true);
        frames.add(frame);
        ImageView icon = new ImageView(icon(relic.id()));
        icon.setFitWidth(CARD_ICON - 20);
        icon.setPreserveRatio(true);
        StackPane art = new StackPane(frame, icon);

        Label name = new Label(relic.name());
        name.setStyle("-fx-font-size: 17px; -fx-font-weight: bold;");
        // a long name (Lie Detector Optic) wraps onto two lines instead of being cut off
        name.setWrapText(true);
        name.setTextAlignment(TextAlignment.CENTER);
        name.setMaxWidth(160);
        name.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        Label description = new Label(relic.description());
        description.setWrapText(true);
        description.setTextAlignment(TextAlignment.CENTER);
        description.setMaxWidth(160);
        description.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        Label key = new Label("[" + (index + 1) + "]");
        key.getStyleClass().add(Theme.HINT_CLASS);
        VBox face = new VBox(8, art, name, description, key);
        face.setAlignment(Pos.TOP_CENTER);

        Button card = new Button(null, face);
        card.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        // a fixed card size, so wrapped descriptions never stretch one card past the others
        card.setMinSize(CARD_WIDTH, CARD_HEIGHT);
        card.setPrefSize(CARD_WIDTH, CARD_HEIGHT);
        card.setMaxSize(CARD_WIDTH, CARD_HEIGHT);
        card.setAccessibleText((index + 1) + ": " + relic.name() + ". " + relic.description());
        card.setOnAction(e -> choose(index, relic));
        // gold under the mouse or the keyboard, chosen while Enter or click is held
        boolean[] enterPressed = {false};
        Runnable lit = () -> frame.setImage(load(framePath(
                chosen, card.isPressed() || enterPressed[0], card.isHover(), card.isFocused())));
        card.hoverProperty().addListener((o, was, is) -> lit.run());
        card.focusedProperty().addListener((o, was, is) -> {
            if (!is) {
                enterPressed[0] = false;
            }
            lit.run();
        });
        card.pressedProperty().addListener((o, was, is) -> lit.run());
        card.addEventHandler(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ENTER && !chosen) {
                enterPressed[0] = true;
                lit.run();
                e.consume();
            }
        });
        card.addEventHandler(KeyEvent.KEY_RELEASED, e -> {
            if (e.getCode() == KeyCode.ENTER && enterPressed[0]) {
                enterPressed[0] = false;
                e.consume();
                choose(index, relic);
            }
        });
        return card;
    }

    static String framePath(boolean chosen, boolean pressed, boolean hovered, boolean focused) {
        if (chosen || pressed) {
            return "/items/relic_frames/frame_chosen.png";
        }
        return (hovered || focused)
                ? "/items/relic_frames/frame_gold.png"
                : "/items/relic_frames/frame_default.png";
    }

    /** The cards rise in one after another. */
    private void enter(List<Button> buttons) {
        if (reducedMotion) {
            return;
        }
        for (int i = 0; i < buttons.size(); i++) {
            Button card = buttons.get(i);
            card.setOpacity(0);
            card.setTranslateY(18);
            FadeTransition fade = new FadeTransition(CARD_RISE, card);
            fade.setToValue(1);
            TranslateTransition rise = new TranslateTransition(CARD_RISE, card);
            rise.setToY(0);
            ParallelTransition both = new ParallelTransition(fade, rise);
            both.setDelay(CARD_DELAY.multiply(i));
            both.play();
        }
    }

    private void choose(int index, Relic relic) {
        if (chosen) {
            return;
        }
        chosen = true;
        setResult(relic);
        frames.get(index).setImage(load("/items/relic_frames/frame_chosen.png"));
        if (reducedMotion) {
            close();
            return;
        }
        // a short beat on the chosen frame so the pick registers before the dialog goes
        ScaleTransition pop = new ScaleTransition(Duration.millis(140), frames.get(index).getParent());
        pop.setToX(1.08);
        pop.setToY(1.08);
        pop.setAutoReverse(true);
        pop.setCycleCount(2);
        pop.play();
        PauseTransition hold = new PauseTransition(CHOSEN_HOLD);
        hold.setOnFinished(e -> close());
        hold.play();
    }

    private static Image load(String path) {
        URL url = com.viscera.client.ui.ResourceLoader.url(RelicChoiceDialog.class, path);
        return url == null ? null : new Image(url.toExternalForm());
    }

    private static int numberOf(KeyCode code) {
        return switch (code) {
            case DIGIT1, NUMPAD1 -> 1;
            case DIGIT2, NUMPAD2 -> 2;
            case DIGIT3, NUMPAD3 -> 3;
            default -> 0;
        };
    }
}
