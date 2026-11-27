package com.viscera.client.ui.component;

import com.viscera.client.ui.Theme;
import com.viscera.client.ui.input.GameAction;
import com.viscera.client.ui.input.KeyBindingConfig;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * Side panel with the host, trust, turn and enemy readouts and the action
 * buttons. Every value is shown as text as well as a bar, so colour is never
 * the only cue. It reads top to bottom in order of urgency: who you are and how
 * long they'll last, how far they trust you, the turn against par, the nearest
 * threat, then what you can do.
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
    private final Label role = new Label();
    private final Label hostName = new Label();
    private final Label lifeName = new Label();
    private final Label lifeValue = new Label();
    private final ProgressBar lifeBar = meter("Host life", Theme.PARASITE);
    private final Label trustValue = new Label();
    private final ProgressBar trustBar = meter("Trust", Theme.SHIMMER);
    private final Label turnChip = new Label();
    private final Label liesChip = new Label();
    private final Label enemyName = new Label();
    private final Label enemyValue = new Label();
    private final ProgressBar enemyBar = meter("Enemy health", Theme.DANGER);
    private final VBox enemyBox;
    private final Button attack = new Button();
    private final Button ability = new Button();
    private final Button recall = new Button();
    private final Button eject = new Button();
    private final Button skip = new Button();

    /**
     * Builds the HUD.
     *
     * @param bindings keys shown on the buttons
     * @param onAction called with the action of a pressed button
     */
    public GameHud(KeyBindingConfig bindings, Consumer<GameAction> onAction) {
        // tight enough that the HUD and the D-pad fit beside the map at 1280×720 without a scrollbar
        super(10);
        this.bindings = Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(onAction, "onAction");
        getStyleClass().add(Theme.CARD_CLASS);
        setPadding(new Insets(14));

        role.getStyleClass().add(Theme.EYEBROW_CLASS);
        hostName.setStyle("-fx-font-size: 21px; -fx-font-weight: bold;");
        VBox who = new VBox(2, role, hostName);

        VBox life = new VBox(5, row(lifeName, lifeValue), lifeBar);
        Label trustName = new Label("Trust");
        trustName.getStyleClass().add(Theme.DIM_CLASS);
        VBox trust = new VBox(5, row(trustName, trustValue), trustBar);

        turnChip.getStyleClass().add(Theme.CHIP_CLASS);
        liesChip.getStyleClass().add(Theme.CHIP_CLASS);
        HBox chips = new HBox(6, turnChip, liesChip);

        enemyName.setStyle("-fx-font-weight: bold;");
        enemyBox = new VBox(5, row(enemyName, enemyValue), enemyBar);
        enemyBox.setPadding(new Insets(10, 12, 10, 12));
        enemyBox.setStyle("-fx-background-color: " + Theme.SURFACE_RAISED + "; -fx-background-radius: 8px;"
                + " -fx-border-color: #3A2025; -fx-border-radius: 8px;");

        Label actions = new Label("ACTIONS");
        actions.getStyleClass().add(Theme.EYEBROW_CLASS);
        GridPane grid = new GridPane();
        grid.setHgap(6);
        grid.setVgap(6);
        ColumnConstraints half = new ColumnConstraints();
        half.setPercentWidth(50);
        grid.getColumnConstraints().addAll(half, half);
        grid.add(attack, 0, 0);
        grid.add(ability, 1, 0);
        grid.add(recall, 0, 1);
        grid.add(eject, 1, 1);
        grid.add(skip, 0, 2, 2, 1);

        getChildren().addAll(who, life, trust, chips, enemyBox, actions, grid);
        VBox.setMargin(actions, new Insets(2, 0, -6, 0));
        wire(attack, GameAction.ATTACK, onAction);
        wire(ability, GameAction.ABILITY, onAction);
        wire(recall, GameAction.RECALL, onAction);
        wire(eject, GameAction.EJECT, onAction);
        wire(skip, GameAction.SKIP, onAction);
    }

    /**
     * Shows one turn's values.
     *
     * @param s the values
     */
    public void update(Snapshot s) {
        role.setText(s.hostless() ? "HOSTLESS" : "POSSESSED HOST");
        role.setStyle(s.hostless() ? "-fx-text-fill: " + Theme.DANGER + ";" : "");
        // the label above already says HOSTLESS, so the name doesn't repeat it
        hostName.setText(s.hostless() ? s.host().replace(" (hostless)", "") : s.host());
        if (s.hostless()) {
            lifeName.setText("⚠ Find a host");
            lifeName.setStyle("-fx-text-fill: " + Theme.DANGER + "; -fx-font-weight: bold;");
            lifeValue.setText(s.life() + " turns left");
            lifeBar.setStyle("-fx-accent: " + Theme.DANGER + ";");
        } else {
            lifeName.setText("Life");
            lifeName.setStyle("-fx-text-fill: " + Theme.TEXT_DIM + ";");
            lifeValue.setText(s.life() + " / " + s.maxLife());
            lifeBar.setStyle("-fx-accent: " + Theme.PARASITE + ";");
        }
        lifeBar.setProgress(s.maxLife() == 0 ? 0 : (double) s.life() / s.maxLife());
        trustValue.setText(s.trust() + " / 100");
        trustBar.setProgress(s.trust() / 100.0);
        // par and recalls are 0 / -1 when the run doesn't report them
        turnChip.setText(s.par() > 0 ? "Turn " + s.turn() + " · par " + s.par() : "Turn " + s.turn());
        liesChip.setText(lieProgress(s.lies(), s.liesToEject()));
        if (s.enemyName() == null) {
            enemyName.setText("No enemy in sight");
            enemyName.setStyle("-fx-text-fill: " + Theme.TEXT_MUTED + ";");
            enemyValue.setText("");
            enemyBar.setVisible(false);
            enemyBar.setManaged(false);
        } else {
            enemyName.setText(s.enemyName());
            enemyName.setStyle("-fx-font-weight: bold;");
            enemyValue.setText(s.enemyHp() + " / " + s.enemyMaxHp());
            enemyBar.setVisible(true);
            enemyBar.setManaged(true);
            enemyBar.setProgress(s.enemyMaxHp() == 0 ? 0 : (double) s.enemyHp() / s.enemyMaxHp());
        }

        set(attack, "Attack", GameAction.ATTACK, s.hostless());
        if (s.abilityName() == null) {
            set(ability, "Ability", GameAction.ABILITY, true);
        } else if (s.cooldown() > 0) {
            set(ability, s.abilityName() + " " + s.cooldown(), GameAction.ABILITY, true);
        } else {
            set(ability, s.abilityName(), GameAction.ABILITY, false);
        }
        set(recall, s.recalls() >= 0 ? "Recall " + s.recalls() : "Recall", GameAction.RECALL, s.recalls() == 0);
        set(eject, "Eject", GameAction.EJECT, !s.ejectUnlocked());
        set(skip, "Skip turn", GameAction.SKIP, false);
    }

    /** A button's text with its key as a small tag beside it. */
    private void set(Button button, String text, GameAction action, boolean disabled) {
        Label name = new Label(text);
        Label key = new Label(bindings.describe(action));
        key.getStyleClass().add(Theme.CHIP_CLASS);
        key.setStyle("-fx-padding: 0 6px; -fx-font-size: 11px;");
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox face = new HBox(6, name, gap, key);
        face.setAlignment(Pos.CENTER_LEFT);
        button.setGraphic(face);
        button.setText(text);
        button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        button.setDisable(disabled);
        button.setAccessibleText(text + ", key " + bindings.describe(action));
    }

    private static HBox row(Label left, Label right) {
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        right.setStyle("-fx-font-weight: bold;");
        HBox row = new HBox(left, gap, right);
        row.setAlignment(Pos.BASELINE_LEFT);
        return row;
    }

    private static void wire(Button button, GameAction action, Consumer<GameAction> onAction) {
        button.setMaxWidth(Double.MAX_VALUE);
        button.setStyle("-fx-padding: 7px 10px;");
        // the keyboard drives the game, so the buttons don't take focus away from the map
        button.setFocusTraversable(false);
        button.setAccessibleText(action.label());
        button.setOnAction(e -> onAction.accept(action));
    }

    private static ProgressBar meter(String name, String color) {
        ProgressBar bar = new ProgressBar(0);
        bar.setMaxWidth(Double.MAX_VALUE);
        bar.setPrefHeight(12);
        bar.setAccessibleText(name);
        bar.setStyle("-fx-accent: " + color + ";");
        return bar;
    }

    /**
     * The text on the eject progress: lies caught so far, or that eject is ready.
     *
     * @param lies        lies caught on the current host
     * @param liesToEject lies needed to unlock eject
     * @return for example {@code lies 1/2} or {@code eject ready}
     */
    static String lieProgress(int lies, int liesToEject) {
        return lies >= liesToEject ? "eject ready" : "lies " + lies + "/" + liesToEject;
    }

}
