package com.viscera.client.ui.screen;

import com.viscera.client.ui.Theme;
import com.viscera.client.ui.input.SeedParser;
import com.viscera.client.ui.state.RunRecords.FloorResult;
import com.viscera.client.ui.state.RunRecords.RunSummary;
import com.viscera.client.ui.state.ScoreFormula;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.function.Function;

/**
 * Shown when a run ends: score for each floor, lies, turns against par,
 * hosts used, relics, the total and the seed.
 */
public final class RunSummaryScreen implements Screen {

    private final VBox root = new VBox(14);
    private final Button menu = new Button("Main menu");

    /**
     * Builds the summary.
     *
     * @param screens manager used to navigate
     * @param summary the finished run
     */
    public RunSummaryScreen(ScreenManager screens, RunSummary summary) {
        String headingText = summary.victory() ? "Victory!"
                : summary.floors().isEmpty() ? "Run over" : "Floor cleared";
        Label heading = new Label(headingText);
        heading.getStyleClass().add(Theme.TITLE_CLASS);
        Label who = new Label(summary.label() + "  ·  seed " + SeedParser.format(summary.seed()));

        TableView<FloorResult> table = new TableView<>();
        table.getColumns().add(column("Floor", FloorResult::floor));
        table.getColumns().add(column("Host life", FloorResult::hostLifeLeft));
        table.getColumns().add(column("Turns / par", f -> f.turns() + " / " + f.par()));
        table.getColumns().add(column("Lies", FloorResult::liesCaught));
        table.getColumns().add(column("Relic", f -> f.relic() == null ? "-" : f.relic()));
        table.getColumns().add(column("Score", FloorResult::score));
        table.getItems().setAll(summary.floors());
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPrefHeight(220);
        table.setAccessibleText("Score for each floor");
        VBox.setVgrow(table, Priority.ALWAYS);

        Label formula = new Label("Floor score = " + ScoreFormula.BASE + " + " + ScoreFormula.PER_LIFE
                + " × host life + " + ScoreFormula.PER_TURN_UNDER_PAR + " × turns under par − "
                + ScoreFormula.PER_LIE + " × lies");
        formula.getStyleClass().add(Theme.HINT_CLASS);
        Label hosts = new Label("Hosts used: " + String.join(", ", summary.hostsUsed())
                + "   ·   Lies caught: " + summary.totalLies());
        Label total = new Label("Total score: " + summary.total());
        total.getStyleClass().add(Theme.SUBTITLE_CLASS);

        menu.setDefaultButton(true);
        menu.setOnAction(e -> screens.back());
        HBox actions = new HBox(10, menu);

        root.setPadding(new Insets(40));
        root.setAlignment(Pos.TOP_LEFT);
        root.getChildren().addAll(heading, who, table, formula, hosts, total, actions);
    }

    private static <T> TableColumn<FloorResult, T> column(String name, Function<FloorResult, T> value) {
        TableColumn<FloorResult, T> col = new TableColumn<>(name);
        col.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(value.apply(cell.getValue())));
        col.setSortable(false);
        return col;
    }

    @Override
    public Parent root() {
        return root;
    }

    @Override
    public String title() {
        return "Viscera | Run summary";
    }

    @Override
    public void onShow() {
        menu.requestFocus();
    }
}
