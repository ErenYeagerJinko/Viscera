package com.viscera.client.ui.component;

import com.viscera.client.ui.Theme;
import com.viscera.client.ui.state.RunRecords.Relic;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Asks the player to pick 1 of the relics offered after a floor. Each relic
 * is a large button; the number keys 1 to 3 also pick.
 */
public final class RelicChoiceDialog extends Dialog<Relic> {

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
        VBox content = new VBox(10, heading);
        content.setPadding(new Insets(8));
        for (int i = 0; i < offers.size(); i++) {
            Relic relic = offers.get(i);
            Button pick = new Button((i + 1) + ".  " + relic.name() + "\n" + relic.description());
            pick.setMaxWidth(Double.MAX_VALUE);
            pick.setWrapText(true);
            pick.setAccessibleText(relic.name() + ": " + relic.description());
            pick.setOnAction(e -> choose(relic));
            content.getChildren().add(pick);
        }
        Label hint = new Label("Press 1 to " + offers.size() + ", or click a relic.");
        hint.getStyleClass().add(Theme.HINT_CLASS);
        content.getChildren().add(hint);

        getDialogPane().setContent(content);
        getDialogPane().getStylesheets().add(Theme.stylesheet());
        getDialogPane().setPrefWidth(460);
        // a hidden cancel button lets the window's close button work; closing skips the relic
        getDialogPane().getButtonTypes().add(ButtonType.CANCEL);
        getDialogPane().lookupButton(ButtonType.CANCEL).setVisible(false);
        getDialogPane().addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            int n = numberOf(e.getCode());
            if (n >= 1 && n <= offers.size()) {
                choose(offers.get(n - 1));
                e.consume();
            }
        });
        setResultConverter(button -> null);
    }

    private void choose(Relic relic) {
        setResult(relic);
        close();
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
