package com.viscera.client.ui.component;

import com.viscera.client.ui.Theme;
import com.viscera.client.ui.input.GameAction;
import com.viscera.client.ui.input.KeyBindingConfig;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.VBox;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * Side panel with the host, trust, turn and enemy readouts and the action
 * buttons. Every value is shown as text as well as a bar, so colour is never
 * the only cue.
 */
public final class GameHud extends VBox {

    /**
     * Everything the HUD shows for one turn.
     *
     * @param host           host name, or a hostless label
     * @param life           host life, or hostless turns left
     * @param maxLife        maximum of {@code life}
     * @param hostless       true while the parasite has no host
     * @param trust          trust, 0 to 100
     * @param turn           turns taken on this floor
     * @param par            par for this floor
     * @param recalls        recalls left
     * @param lies           lies caught on this host
     * @param liesToEject    lies needed before eject unlocks
     * @param ejectUnlocked  true when eject can be used
     * @param abilityName    the host's ability, or {@code null} while hostless
     * @param cooldown       moves until the ability is ready, 0 when ready
     * @param enemyName      nearest visible enemy, or {@code null} if none
     * @param enemyHp        that enemy's hit points
     * @param enemyMaxHp     that enemy's maximum hit points
     */
    public record Snapshot(String host, int life, int maxLife, boolean hostless, int trust, int turn, int par,
                           int recalls, int lies, int liesToEject, boolean ejectUnlocked, String abilityName,
                           int cooldown, String enemyName, int enemyHp, int enemyMaxHp) {
    }

    private final KeyBindingConfig bindings;
    private final Label hostName = new Label();
    private final Label lifeText = new Label();
    private final ProgressBar lifeBar = meter("Host life", Theme.PARASITE);
    private final Label trustText = new Label();
    private final ProgressBar trustBar = meter("Trust", Theme.SHIMMER);
    private final Label turnText = new Label();
    private final Label enemyText = new Label();
    private final ProgressBar enemyBar = meter("Enemy health", Theme.DANGER);
    private final Button attack = new Button();
    private final Button ability = new Button();
    private final Button recall = new Button();
    private final Button eject = new Button();
    private final Button skip = new Button();

    /**
     * Builds the HUD.
     *
     * @param bindings key bindings, shown on the buttons
     * @param onAction called when an action button is pressed
     */
    public GameHud(KeyBindingConfig bindings, Consumer<GameAction> onAction) {
        super(8);
        this.bindings = Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(onAction, "onAction");
        setPadding(new Insets(16));
        setStyle("-fx-background-color: #201923;");
        hostName.getStyleClass().add(Theme.SUBTITLE_CLASS);
        Label actions = new Label("Actions");
        VBox.setMargin(actions, new Insets(8, 0, 0, 0));
        getChildren().addAll(new Label("Possessed host"), hostName, lifeText, lifeBar, trustText, trustBar,
                turnText, enemyText, enemyBar, actions, attack, ability, recall, eject, skip);
        wire(attack, GameAction.ATTACK, onAction);
        wire(ability, GameAction.ABILITY, onAction);
        wire(recall, GameAction.RECALL, onAction);
        wire(eject, GameAction.EJECT, onAction);
        wire(skip, GameAction.SKIP, onAction);
    }

    /**
     * Shows the values for the current turn.
     *
     * @param s the values
     */
    public void update(Snapshot s) {
        hostName.setText(s.host());
        if (s.hostless()) {
            lifeText.setText("⚠ Hostless: " + s.life() + " turns left");
        } else {
            lifeText.setText("Life  " + s.life() + " / " + s.maxLife());
        }
        lifeBar.setProgress(s.maxLife() == 0 ? 0 : (double) s.life() / s.maxLife());
        trustText.setText("Trust  " + s.trust() + " / 100");
        trustBar.setProgress(s.trust() / 100.0);
        // par and recalls are 0 / -1 when the run doesn't report them
        turnText.setText(s.par() > 0 ? "Turn  " + s.turn() + " / par " + s.par() : "Turn  " + s.turn());
        if (s.enemyName() == null) {
            enemyText.setText("No enemy in sight");
            enemyBar.setVisible(false);
        } else {
            enemyText.setText(s.enemyName() + "  " + s.enemyHp() + " / " + s.enemyMaxHp());
            enemyBar.setVisible(true);
            enemyBar.setProgress(s.enemyMaxHp() == 0 ? 0 : (double) s.enemyHp() / s.enemyMaxHp());
        }

        attack.setText(label("Attack", GameAction.ATTACK));
        attack.setDisable(s.hostless());
        if (s.abilityName() == null) {
            ability.setText(label("Ability", GameAction.ABILITY));
            ability.setDisable(true);
        } else if (s.cooldown() > 0) {
            ability.setText(label(s.abilityName() + " (" + s.cooldown() + ")", GameAction.ABILITY));
            ability.setDisable(true);
        } else {
            ability.setText(label(s.abilityName(), GameAction.ABILITY));
            ability.setDisable(false);
        }
        recall.setText(label(s.recalls() >= 0 ? "Recall (" + s.recalls() + " left)" : "Recall", GameAction.RECALL));
        recall.setDisable(s.recalls() == 0);
        eject.setText(label("Eject (" + lieProgress(s.lies(), s.liesToEject()) + ")", GameAction.EJECT));
        eject.setDisable(!s.ejectUnlocked());
        skip.setText(label("Skip turn", GameAction.SKIP));
    }

    private String label(String text, GameAction action) {
        return text + "   [" + bindings.describe(action) + "]";
    }

    private static void wire(Button button, GameAction action, Consumer<GameAction> onAction) {
        button.setMaxWidth(Double.MAX_VALUE);
        // the keyboard drives the game, so the buttons don't take focus away from the map
        button.setFocusTraversable(false);
        button.setAccessibleText(action.label());
        button.setOnAction(e -> onAction.accept(action));
    }

    private static ProgressBar meter(String name, String color) {
        ProgressBar bar = new ProgressBar(0);
        bar.setMaxWidth(Double.MAX_VALUE);
        bar.setAccessibleText(name);
        bar.setStyle("-fx-accent: " + color + ";");
        return bar;
    }

    /** Lies caught towards unlocking eject: "lies 1/2", then "eject ready" instead of counting past the goal.
     * @param lies lies caught on this host
     * @param liesToEject lies needed to eject
     * @return the short progress text
     */
    static String lieProgress(int lies, int liesToEject) {
        return lies >= liesToEject ? "eject ready" : "lies " + lies + "/" + liesToEject;
    }
}
