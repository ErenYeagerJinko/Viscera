package com.viscera.client.ui.screen;

import com.viscera.client.ui.Theme;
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
    private final javafx.scene.layout.StackPane frame = new javafx.scene.layout.StackPane(root);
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
        Label who = new Label(summary.label() + "  ·  seed " + SeedParser.format(summary.seed())
                + (summary.cause() != null && summary.endFloor() > 0 ? "  ·  ended on floor " + summary.endFloor() : ""));
        who.getStyleClass().add(Theme.SUBTITLE_CLASS);

        VBox floors = new VBox(8);
        if (summary.floors().isEmpty()) {
            Label none = new Label("No floor was cleared this run.");
            none.getStyleClass().add(Theme.HINT_CLASS);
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
            what.setStyle("-fx-font-size: 17px; -fx-font-weight: bold;");
            what.setWrapText(true);
            Label next = new Label("Next time: " + summary.tip());
            next.getStyleClass().add(Theme.DIM_CLASS);
            next.setWrapText(true);
            Label small = new Label("WHAT HAPPENED");
            small.getStyleClass().add(Theme.EYEBROW_CLASS);
            small.setStyle("-fx-text-fill: " + Theme.DANGER + ";");
            VBox card = new VBox(6, small, what, next);
            card.getStyleClass().add(Theme.CARD_CLASS);
            card.setStyle("-fx-border-color: #5A2A26;");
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
        total.setStyle("-fx-font-size: 34px; -fx-font-weight: bold; -fx-text-fill: " + Theme.PARASITE + ";");
        total.setText(totalText(reducedMotion ? summary.total() : 0));
        total.setAccessibleText("Total score " + summary.total());

        menu.setDefaultButton(true);
        menu.getStyleClass().add(Theme.PRIMARY_CLASS);
        menu.setOnAction(e -> screens.back());
        HBox actions = new HBox(10, menu);

        Label small = new Label("RUN SUMMARY");
        small.getStyleClass().add(Theme.EYEBROW_CLASS);
        VBox.setMargin(small, new Insets(0, 0, -12, 0));
        root.setPadding(new Insets(36, 40, 30, 40));
        root.setAlignment(Pos.TOP_LEFT);
        root.setMaxWidth(com.viscera.client.ui.component.Page.CONTENT_WIDTH);
        root.getChildren().addAll(small, heading, who, scroll, formula, hosts, total, actions);
        frame.setAlignment(Pos.TOP_CENTER);
    }

    /** One floor: its number, how the score was made, the relic and the score. */
    private Node row(FloorResult f) {
        Label floor = new Label("Floor " + f.floor());
        floor.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        floor.setMinWidth(80);

        HBox parts = new HBox(14);
        parts.setAlignment(Pos.CENTER_LEFT);
        StringBuilder spoken = new StringBuilder("Floor " + f.floor() + ": ");
        for (ScoreFormula.Part p : ScoreFormula.parts(f.hostLifeLeft(), f.par(), f.turns(), f.liesCaught())) {
            String sign = p.points() < 0 ? "−" : "+";
            String text = p.name().equals("base") ? "base " + p.points()
                    : p.name() + " " + p.detail() + " = " + sign + Math.abs(p.points());
            Label part = new Label(text);
            if (p.points() < 0) {
                part.setStyle("-fx-text-fill: " + Theme.DANGER + ";");
            } else if (p.points() == 0 && !p.name().equals("base")) {
                part.setStyle("-fx-opacity: 0.55;");
            }
            parts.getChildren().add(part);
            spoken.append(text).append(", ");
        }
        Label turns = new Label(f.turns() + " / " + f.par() + " turns");
        turns.getStyleClass().add(Theme.HINT_CLASS);

        VBox middle = new VBox(4, parts, turns);
        HBox.setHgrow(middle, Priority.ALWAYS);

        HBox relic = new HBox(6);
        relic.setAlignment(Pos.CENTER_LEFT);
        relic.setMinWidth(150);
        if (f.relic() != null) {
            Image icon = RunRecords.catalog().stream().filter(r -> r.name().equals(f.relic())).findFirst()
                    .map(r -> RelicChoiceDialog.icon(r.id())).orElse(null);
            if (icon != null) {
                ImageView view = new ImageView(icon);
                view.setFitHeight(34);
                view.setPreserveRatio(true);
                relic.getChildren().add(view);
            }
            relic.getChildren().add(new Label(f.relic()));
            spoken.append("relic ").append(f.relic()).append(", ");
        } else {
            Label none = new Label("no relic");
            none.getStyleClass().add(Theme.HINT_CLASS);
            relic.getChildren().add(none);
        }

        Label score = new Label(String.valueOf(f.score()));
        score.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: " + Theme.SHIMMER + ";");
        score.setMinWidth(70);
        score.setAlignment(Pos.CENTER_RIGHT);

        HBox row = new HBox(16, floor, middle, relic, spacer(), score);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(10, 16, 10, 16));
        row.setStyle("-fx-background-color: " + Theme.WALL + "; -fx-border-color: " + Theme.WALL_TOP
                + "; -fx-background-radius: 6; -fx-border-radius: 6;");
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
