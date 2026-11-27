package com.viscera.client.ui.screen;

import com.viscera.client.ui.Theme;
import com.viscera.client.ui.component.Page;
import com.viscera.client.ui.component.RelicChoiceDialog;
import com.viscera.client.ui.input.SeedParser;
import com.viscera.client.ui.state.ClientSettings;
import com.viscera.client.ui.state.RunRecords;
import com.viscera.client.ui.state.RunRecords.FloorResult;
import com.viscera.client.ui.state.RunRecords.RunSummary;
import com.viscera.client.ui.state.ScoreFormula;
import javafx.animation.AnimationTimer;
import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;

/**
 * Shown when a run ends: each floor's score with how it was made (base, life, turns under par,
 * lies), the relic taken, hosts used, the total and the seed. The floors appear one after
 * another and the total counts up; with reduced motion everything shows at once.
 */
public final class RunSummaryScreen implements Screen {

    private static final Duration ROW_DELAY = Duration.millis(220);
    private static final Duration ROW_RISE = Duration.millis(260);
    private static final double COUNT_SECONDS = 1.2;

    private final VBox root = new VBox(14);
    private final StackPane frame;
    private final Button menu = new Button("Main menu");
    private final List<Node> rows = new ArrayList<>();
    private final Label total = new Label();
    private final RunSummary summary;
    private final boolean reducedMotion = ClientSettings.shared().reducedMotion();
    private AnimationTimer counter;

    /**
     * Builds the summary.
     *
     * @param screens manager used to navigate
     * @param summary the finished run
     */
    public RunSummaryScreen(ScreenManager screens, RunSummary summary) {
        this.summary = summary;
        String headingText = heading(summary);
        Label heading = new Label(headingText);
        heading.getStyleClass().add(Theme.TITLE_CLASS);
        if (summary.victory()) {
            heading.setStyle("-fx-text-fill: " + Theme.PARASITE + ";");
        } else if (summary.cause() != null || summary.floors().isEmpty()) {
            heading.setStyle("-fx-text-fill: #E87D70;");
        }
        Label who = new Label(summary.label() + "  ·  seed " + SeedParser.format(summary.seed())
                + (summary.cause() != null && summary.endFloor() > 0 ? "  ·  ended on floor " + summary.endFloor() : ""));
        who.getStyleClass().add(Theme.DIM_CLASS);

        VBox floors = new VBox(10);
        if (summary.floors().isEmpty()) {
            VBox none = Page.card(0, Page.emptyState("No floor was cleared this run.",
                    "Reach the floor exit to record floor scores and relics."));
            none.setAlignment(Pos.CENTER);
            floors.getChildren().add(none);
        }
        for (FloorResult f : summary.floors()) {
            Node row = row(f);
            rows.add(row);
            floors.getChildren().add(row);
        }
        if (summary.cause() != null) {
            // a lost run says why, and what to try next time, before the numbers
            Label what = new Label(summary.cause());
            what.setStyle("-fx-font-size: 16.5px; -fx-font-weight: bold; -fx-text-fill: #F5EFEA;");
            what.setWrapText(true);
            Label next = new Label("Next time: " + summary.tip());
            next.getStyleClass().add(Theme.DIM_CLASS);
            next.setWrapText(true);
            Label small = new Label("WHAT HAPPENED");
            small.getStyleClass().add(Theme.EYEBROW_CLASS);
            small.setStyle("-fx-text-fill: " + Theme.DANGER + ";");
            VBox card = new VBox(6, small, what, next);
            card.getStyleClass().add(Theme.CARD_CLASS);
            card.setStyle("-fx-background-color: #140709, rgba(232, 85, 61, 0.35), linear-gradient(to bottom, #251114, #150A0C);"
                    + " -fx-background-insets: 0, 1, 2; -fx-background-radius: 5px, 4px, 4px; -fx-padding: 18px;");
            floors.getChildren().add(0, card);
        }
        ScrollPane scroll = new ScrollPane(floors);
        scroll.setFitToWidth(true);
        // as tall as the floors and no taller, so the total sits right under them; with many
        // floors on a small window it shrinks and scrolls instead
        scroll.prefViewportHeightProperty().bind(floors.heightProperty());
        scroll.setMaxHeight(Region.USE_PREF_SIZE);
        VBox.setVgrow(scroll, Priority.SOMETIMES);

        Label formula = new Label("Floor score = " + ScoreFormula.BASE + " + " + ScoreFormula.PER_LIFE
                + " × host life + " + ScoreFormula.PER_TURN_UNDER_PAR + " × turns under par − "
                + ScoreFormula.PER_LIE + " × lies (never below 0)");
        formula.getStyleClass().add(Theme.HINT_CLASS);
        Label hosts = new Label("Hosts used: " + (summary.hostsUsed().isEmpty() ? "none"
                : String.join(", ", summary.hostsUsed())) + "   ·   Lies caught: " + summary.totalLies());
        hosts.getStyleClass().add(Theme.DIM_CLASS);
        total.setStyle("-fx-font-family: \"Georgia\", serif; -fx-font-size: 32px; -fx-font-weight: bold; -fx-text-fill: "
                + Theme.PARASITE + ";");
        total.setText(totalText(reducedMotion ? summary.total() : 0));
        total.setAccessibleText("Total score " + summary.total());

        menu.setDefaultButton(true);
        menu.getStyleClass().add(Theme.PRIMARY_CLASS);
        menu.setMinWidth(160);
        menu.setPrefHeight(44);
        menu.setOnAction(e -> screens.back());
        HBox tallyBar = new HBox(16, total, spacer(), menu);
        tallyBar.setAlignment(Pos.CENTER_LEFT);
        tallyBar.setPadding(new Insets(12, 0, 0, 0));

        Label small = new Label("RUN SUMMARY");
        small.getStyleClass().add(Theme.EYEBROW_CLASS);
        VBox.setMargin(small, new Insets(0, 0, -10, 0));
        VBox headerTexts = new VBox(2, small, heading, who);
        Label seedBadge = new Label("SEED " + SeedParser.format(summary.seed()));
        seedBadge.getStyleClass().add(Theme.CHIP_CLASS);
        HBox topHeader = new HBox(16, headerTexts, spacer(), seedBadge);
        topHeader.setAlignment(Pos.TOP_LEFT);

        Region bottomPush = new Region();
        VBox.setVgrow(bottomPush, Priority.ALWAYS);

        root.setPadding(new Insets(28, 40, 26, 40));
        root.setAlignment(Pos.TOP_LEFT);
        root.setMaxWidth(Page.CONTENT_WIDTH);
        root.getChildren().addAll(topHeader, Page.rule(), scroll, formula, hosts, bottomPush, Page.rule(), tallyBar);
        frame = Page.backdrop(root);
        StackPane.setAlignment(root, Pos.TOP_CENTER);
    }

    /** One floor: its number, how the score was made, the relic and the score. */
    private Node row(FloorResult f) {
        Label floor = new Label("Floor " + f.floor());
        floor.setStyle("-fx-font-size: 17px; -fx-font-weight: bold; -fx-text-fill: #F2ECE8;");
        Label turns = new Label(f.turns() + " / " + f.par() + " turns");
        turns.getStyleClass().add(Theme.HINT_CLASS);
        VBox leftCol = new VBox(3, floor, turns);
        leftCol.setMinWidth(100);

        HBox parts = new HBox(8);
        parts.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(parts, Priority.ALWAYS);
        StringBuilder spoken = new StringBuilder("Floor " + f.floor() + ": ");
        for (ScoreFormula.Part p : ScoreFormula.parts(f.hostLifeLeft(), f.par(), f.turns(), f.liesCaught())) {
            String sign = p.points() < 0 ? "−" : "+";
            String label = p.name().equals("base") ? "Base " + p.points()
                    : p.name() + " " + sign + Math.abs(p.points());
            Label part = new Label(label);
            part.getStyleClass().add(Theme.CHIP_CLASS);
            if (p.points() < 0) {
                part.setStyle("-fx-text-fill: " + Theme.DANGER + ";");
            } else if (p.points() > 0 && !p.name().equals("base")) {
                part.setStyle("-fx-text-fill: " + Theme.SHIMMER + ";");
            } else if (p.points() == 0 && !p.name().equals("base")) {
                part.setOpacity(0.45);
            }
            parts.getChildren().add(part);
            spoken.append(label).append(", ");
        }

        HBox relic = new HBox(8);
        relic.setAlignment(Pos.CENTER_LEFT);
        relic.setMinWidth(175);
        if (f.relic() != null) {
            Image icon = RunRecords.catalog().stream().filter(r -> r.name().equals(f.relic())).findFirst()
                    .map(r -> RelicChoiceDialog.icon(r.id())).orElse(null);
            if (icon != null) {
                ImageView view = new ImageView(icon);
                view.setFitHeight(32);
                view.setPreserveRatio(true);
                relic.getChildren().add(view);
            }
            Label relicName = new Label(f.relic());
            relicName.setStyle("-fx-font-weight: bold; -fx-text-fill: #E6E1EA;");
            relic.getChildren().add(relicName);
            spoken.append("relic ").append(f.relic()).append(", ");
        } else {
            Label none = new Label("No relic");
            none.getStyleClass().add(Theme.HINT_CLASS);
            relic.getChildren().add(none);
        }

        Label score = new Label(String.format("%,d", f.score()));
        score.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: " + Theme.SHIMMER + ";");
        score.setMinWidth(74);
        score.setAlignment(Pos.CENTER_RIGHT);

        HBox row = new HBox(18, leftCol, parts, relic, score);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setStyle("-fx-background-color: #08060B, rgba(255, 255, 255, 0.08), linear-gradient(to bottom, #1B1524, #120E19);"
                + " -fx-background-insets: 0, 1, 2; -fx-background-radius: 5px, 4px, 4px; -fx-padding: 12px 18px;");
        row.setAccessibleText(spoken + "score " + f.score());
        return row;
    }

    /**
     * The big heading: a won run, a lost run, or a practice floor that was cleared.
     *
     * @param summary the finished run
     * @return the heading text
     */
    static String heading(RunSummary summary) {
        if (summary.victory()) {
            return "Victory!";
        }
        // a run that ended in death is over, however many floors it cleared first
        return summary.cause() != null || summary.floors().isEmpty() ? "Run over" : "Floor cleared";
    }

    private static Region spacer() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.SOMETIMES);
        return r;
    }

    private static String totalText(long value) {
        return "Total score  " + value;
    }

    @Override
    public Parent root() {
        return frame;
    }

    @Override
    public String title() {
        return "Viscera | Run summary";
    }

    @Override
    public void onShow() {
        menu.requestFocus();
        if (reducedMotion) {
            return;
        }
        for (int i = 0; i < rows.size(); i++) {
            Node row = rows.get(i);
            row.setOpacity(0);
            row.setTranslateX(-24);
            FadeTransition fade = new FadeTransition(ROW_RISE, row);
            fade.setToValue(1);
            TranslateTransition slide = new TranslateTransition(ROW_RISE, row);
            slide.setToX(0);
            ParallelTransition both = new ParallelTransition(fade, slide);
            both.setDelay(ROW_DELAY.multiply(i + 1));
            both.play();
        }
        // the total counts up once the floors are in
        double startAfter = ROW_DELAY.multiply(rows.size() + 1).toSeconds();
        long goal = summary.total();
        counter = new AnimationTimer() {
            private long first = -1;

            @Override
            public void handle(long now) {
                if (first < 0) {
                    first = now;
                }
                double elapsed = (now - first) / 1e9 - startAfter;
                total.setText(totalText(ScoreFormula.countUp(goal, elapsed, COUNT_SECONDS)));
                if (elapsed >= COUNT_SECONDS) {
                    stop();
                }
            }
        };
        counter.start();
    }

    @Override
    public void onHide() {
        if (counter != null) {
            counter.stop();
        }
    }
}
