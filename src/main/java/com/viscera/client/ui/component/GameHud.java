package com.viscera.client.ui.component;

import com.viscera.client.ui.Theme;
import com.viscera.client.ui.input.GameAction;
import com.viscera.client.ui.input.KeyBindingConfig;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Floating top-right status card (host, life bar, trust bar, turn/lies chips, and
 * nearest enemy bar) plus an independent bottom-right two-row glass action bar.
 */
public final class GameHud extends VBox {

    private static final double ACTION_CIRCLE_SIZE = 44;
    private static final double SPACE_WIDTH = 94;
    private static final double SPACE_HEIGHT = 44;

    private static final String CIRCLE_IDLE =
            "-fx-background-color: rgba(255, 255, 255, 0.08); "
            + "-fx-border-color: rgba(255, 255, 255, 0.38); "
            + "-fx-border-width: 2px; "
            + "-fx-background-radius: 999px; "
            + "-fx-border-radius: 999px; "
            + "-fx-text-fill: rgba(255, 255, 255, 0.88); "
            + "-fx-font-size: 13px; -fx-font-weight: bold; -fx-padding: 0;";

    private static final String CIRCLE_HOVER =
            "-fx-background-color: rgba(255, 255, 255, 0.18); "
            + "-fx-border-color: rgba(255, 255, 255, 0.65); "
            + "-fx-border-width: 2px; "
            + "-fx-background-radius: 999px; "
            + "-fx-border-radius: 999px; "
            + "-fx-text-fill: rgba(255, 255, 255, 0.95); "
            + "-fx-font-size: 13px; -fx-font-weight: bold; -fx-padding: 0;";

    private static final String RECT_IDLE =
            "-fx-background-color: rgba(255, 255, 255, 0.08); "
            + "-fx-border-color: rgba(255, 255, 255, 0.38); "
            + "-fx-border-width: 2px; "
            + "-fx-background-radius: 12px; "
            + "-fx-border-radius: 12px; "
            + "-fx-text-fill: rgba(255, 255, 255, 0.88); "
            + "-fx-font-size: 12px; -fx-font-weight: bold; -fx-padding: 0 12px;";

    private static final String RECT_HOVER =
            "-fx-background-color: rgba(255, 255, 255, 0.18); "
            + "-fx-border-color: rgba(255, 255, 255, 0.65); "
            + "-fx-border-width: 2px; "
            + "-fx-background-radius: 12px; "
            + "-fx-border-radius: 12px; "
            + "-fx-text-fill: rgba(255, 255, 255, 0.95); "
            + "-fx-font-size: 12px; -fx-font-weight: bold; -fx-padding: 0 12px;";

    /**
     * Everything the HUD shows for one turn.
     */
    public record Snapshot(String host, int life, int maxLife, boolean hostless, int trust, int turn, int par,
                           int recalls, int lies, int liesToEject, boolean ejectUnlocked, String abilityName,
                           int cooldown, String enemyName, int enemyHp, int enemyMaxHp, List<String> relics) {
        public Snapshot(String host, int life, int maxLife, boolean hostless, int trust, int turn, int par,
                        int recalls, int lies, int liesToEject, boolean ejectUnlocked, String abilityName,
                        int cooldown, String enemyName, int enemyHp, int enemyMaxHp) {
            this(host, life, maxLife, hostless, trust, turn, par, recalls, lies, liesToEject, ejectUnlocked,
                    abilityName, cooldown, enemyName, enemyHp, enemyMaxHp, List.of());
        }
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
    private final Label abilityChip = new Label();
    private final Label relicsLabel = new Label();
    private final VBox relicsBox;
    private final Label enemyName = new Label();
    private final Label enemyValue = new Label();
    private final ProgressBar enemyBar = meter("Enemy health", Theme.DANGER);
    private final VBox enemyBox;

    private final VBox actionBar = new VBox(8);
    private final Button attack = new Button();
    private final Button ability = new Button();
    private final Button recall = new Button();
    private final Button eject = new Button();
    private final Button skip = new Button();

    private final Label attackCaption = caption("Attack");
    private final Label abilityCaption = caption("Ability");
    private final Label recallCaption = caption("Recall");
    private final Label ejectCaption = caption("Eject");
    private final Label skipCaption = caption("Skip");

    /**
     * Builds the top-right status card and the bottom-right action bar.
     *
     * @param bindings keys shown inside each action button
     * @param onAction called with the action of a pressed button
     */
    public GameHud(KeyBindingConfig bindings, Consumer<GameAction> onAction) {
        super(8);
        this.bindings = Objects.requireNonNull(bindings, "bindings");
        Objects.requireNonNull(onAction, "onAction");
        setPadding(new Insets(12, 14, 12, 14));
        setMaxWidth(248);
        setPrefWidth(248);
        setMaxHeight(USE_PREF_SIZE);
        setStyle("-fx-background-color: rgba(11, 10, 15, 0.62); "
                + "-fx-background-radius: 12px; "
                + "-fx-border-color: rgba(255, 255, 255, 0.16); "
                + "-fx-border-radius: 12px;");

        role.getStyleClass().add(Theme.EYEBROW_CLASS);
        hostName.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        VBox who = new VBox(1, role, hostName);

        VBox life = new VBox(4, row(lifeName, lifeValue), lifeBar);
        Label trustName = new Label("Trust");
        trustName.getStyleClass().add(Theme.DIM_CLASS);
        VBox trust = new VBox(4, row(trustName, trustValue), trustBar);

        turnChip.getStyleClass().add(Theme.CHIP_CLASS);
        liesChip.getStyleClass().add(Theme.CHIP_CLASS);
        HBox chips = new HBox(6, turnChip, liesChip);

        abilityChip.getStyleClass().add(Theme.CHIP_CLASS);
        abilityChip.setMaxWidth(Double.MAX_VALUE);

        relicsLabel.setWrapText(true);
        relicsLabel.setStyle("-fx-font-size: 11.5px; -fx-text-fill: " + Theme.SHIMMER + ";");
        relicsBox = new VBox(2, relicsLabel);
        relicsBox.setPadding(new Insets(6, 8, 6, 8));
        relicsBox.setStyle("-fx-background-color: rgba(125, 227, 209, 0.08); -fx-background-radius: 7px;"
                + " -fx-border-color: rgba(125, 227, 209, 0.28); -fx-border-radius: 7px;");

        enemyName.setStyle("-fx-font-weight: bold;");
        enemyBox = new VBox(4, row(enemyName, enemyValue), enemyBar);
        enemyBox.setPadding(new Insets(8, 10, 8, 10));
        enemyBox.setStyle("-fx-background-color: rgba(20, 16, 24, 0.72); -fx-background-radius: 8px;"
                + " -fx-border-color: rgba(226, 75, 74, 0.35); -fx-border-radius: 8px;");

        getChildren().addAll(who, life, trust, chips, abilityChip, relicsBox, enemyBox);

        HBox topRow = new HBox(12,
                keySlot(attack, GameAction.ATTACK, attackCaption, false, onAction),
                keySlot(skip, GameAction.SKIP, skipCaption, true, onAction));
        topRow.setAlignment(Pos.CENTER);
        topRow.setPickOnBounds(false);

        HBox bottomRow = new HBox(12,
                keySlot(ability, GameAction.ABILITY, abilityCaption, false, onAction),
                keySlot(recall, GameAction.RECALL, recallCaption, false, onAction),
                keySlot(eject, GameAction.EJECT, ejectCaption, false, onAction));
        bottomRow.setAlignment(Pos.CENTER);
        bottomRow.setPickOnBounds(false);

        actionBar.setAlignment(Pos.CENTER);
        actionBar.setPickOnBounds(false);
        actionBar.getChildren().addAll(topRow, bottomRow);
    }

    /**
     * Two-row aligned action controls for the bottom-right corner.
     *
     * @return the action bar container
     */
    public VBox actionBar() {
        return actionBar;
    }

    /**
     * Shows one turn's values.
     *
     * @param s the values
     */
    public void update(Snapshot s) {
        role.setText(s.hostless() ? "HOSTLESS" : "POSSESSED HOST");
        role.setStyle(s.hostless() ? "-fx-text-fill: " + Theme.DANGER + ";" : "");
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
        turnChip.setText(s.par() > 0 ? "Turn " + s.turn() + " · par " + s.par() : "Turn " + s.turn());
        liesChip.setText(lieProgress(s.lies(), s.liesToEject()));

        boolean hasAbility = s.abilityName() != null;
        abilityChip.setVisible(hasAbility);
        abilityChip.setManaged(hasAbility);
        if (hasAbility) {
            abilityChip.setText(s.cooldown() > 0
                    ? s.abilityName() + " · Cooldown: " + s.cooldown() + (s.cooldown() == 1 ? " turn" : " turns")
                    : s.abilityName() + " · Ready");
        }

        List<String> relicList = s.relics() == null ? List.of() : s.relics();
        boolean hasRelics = !relicList.isEmpty();
        relicsBox.setVisible(hasRelics);
        relicsBox.setManaged(hasRelics);
        if (hasRelics) {
            relicsLabel.setText("Power-ups: " + String.join(" · ", relicList));
        }

        boolean hasEnemy = s.enemyName() != null;
        enemyBox.setVisible(hasEnemy);
        enemyBox.setManaged(hasEnemy);
        if (hasEnemy) {
            enemyName.setText(s.enemyName());
            enemyName.setStyle("-fx-font-weight: bold;");
            enemyValue.setText(s.enemyHp() + " / " + s.enemyMaxHp());
            enemyBar.setProgress(s.enemyMaxHp() == 0 ? 0 : (double) s.enemyHp() / s.enemyMaxHp());
        }

        updateAction(attack, attackCaption, "Attack", GameAction.ATTACK, s.hostless(), s.hostless() ? 0.45 : 1.0);
        if (s.abilityName() == null) {
            updateAction(ability, abilityCaption, "Ability", GameAction.ABILITY, true, 0.45);
        } else if (s.cooldown() > 0) {
            updateAction(ability, abilityCaption, s.abilityName() + " (" + s.cooldown() + ")", GameAction.ABILITY, true, 0.45);
        } else {
            updateAction(ability, abilityCaption, s.abilityName(), GameAction.ABILITY, false, 1.0);
        }
        String recallLabel = s.recalls() >= 0 ? "Recall (" + s.recalls() + ")" : "Recall";
        updateAction(recall, recallCaption, recallLabel, GameAction.RECALL, s.recalls() == 0, s.recalls() == 0 ? 0.45 : 1.0);
        updateAction(eject, ejectCaption, "Eject", GameAction.EJECT, !s.ejectUnlocked(), !s.ejectUnlocked() ? 0.45 : 1.0);
        updateAction(skip, skipCaption, "Skip", GameAction.SKIP, false, 1.0);
    }

    /** Greys out Skip (Space) when turns cannot be skipped (e.g. during preview or ending). */
    public void setSkipBlocked(boolean blocked) {
        skip.setDisable(blocked);
        double opacity = blocked ? 0.45 : 1.0;
        skip.setOpacity(opacity);
        skipCaption.setOpacity(opacity);
    }

    private VBox keySlot(Button button, GameAction action, Label captionLabel, boolean rectangle,
                         Consumer<GameAction> onAction) {
        String keyText = formatKey(bindings.describe(action));
        button.setText(keyText);
        if (rectangle) {
            button.setMinSize(SPACE_WIDTH, SPACE_HEIGHT);
            button.setPrefSize(SPACE_WIDTH, SPACE_HEIGHT);
            button.setMaxSize(SPACE_WIDTH, SPACE_HEIGHT);
            button.setStyle(RECT_IDLE);
            button.setOnMouseEntered(e -> button.setStyle(RECT_HOVER));
            button.setOnMouseExited(e -> button.setStyle(RECT_IDLE));
        } else {
            button.setMinSize(ACTION_CIRCLE_SIZE, ACTION_CIRCLE_SIZE);
            button.setPrefSize(ACTION_CIRCLE_SIZE, ACTION_CIRCLE_SIZE);
            button.setMaxSize(ACTION_CIRCLE_SIZE, ACTION_CIRCLE_SIZE);
            button.setStyle(CIRCLE_IDLE);
            button.setOnMouseEntered(e -> button.setStyle(CIRCLE_HOVER));
            button.setOnMouseExited(e -> button.setStyle(CIRCLE_IDLE));
        }
        button.setFocusTraversable(false);
        button.setTooltip(new Tooltip(action.label() + " (" + bindings.describe(action) + ")"));
        button.setAccessibleText(action.label() + ", key " + bindings.describe(action));
        button.setOnAction(e -> onAction.accept(action));

        VBox slot = new VBox(4, button, captionLabel);
        slot.setAlignment(Pos.CENTER);
        slot.setPickOnBounds(false);
        return slot;
    }

    private void updateAction(Button button, Label captionLabel, String text, GameAction action,
                              boolean disabled, double opacity) {
        button.setText(formatKey(bindings.describe(action)));
        captionLabel.setText(text);
        button.setDisable(disabled);
        button.setOpacity(opacity);
        captionLabel.setOpacity(opacity);
        button.setAccessibleText(text + ", key " + bindings.describe(action));
    }

    private static Label caption(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: 10.5px; -fx-text-fill: rgba(255, 255, 255, 0.78);");
        return label;
    }

    private static String formatKey(String key) {
        if (key == null) {
            return "";
        }
        return key.toUpperCase(java.util.Locale.ROOT);
    }

    private static HBox row(Label left, Label right) {
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        right.setStyle("-fx-font-weight: bold;");
        HBox row = new HBox(left, gap, right);
        row.setAlignment(Pos.BASELINE_LEFT);
        return row;
    }

    private static ProgressBar meter(String name, String color) {
        ProgressBar bar = new ProgressBar(0);
        bar.setMaxWidth(Double.MAX_VALUE);
        bar.setPrefHeight(10);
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
