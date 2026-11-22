package com.viscera.client.ui.screen;

import com.viscera.client.ui.Theme;
import com.viscera.client.ui.input.SeedParser;
import com.viscera.client.ui.state.ProfileStore;
import com.viscera.client.ui.state.RunRecords;
import com.viscera.client.ui.state.RunRecords.HostStat;
import com.viscera.client.ui.state.RunRecords.RunRecord;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.Function;

/**
 * Top runs, one profile's history and per-host statistics, in three tabs.
 * Shows sample records until the client is connected to the server.
 */
public final class LeaderboardScreen implements Screen {

    /** How many runs the top list shows. */
    public static final int TOP_RUNS = 10;

    private final VBox root = new VBox(14);
    private final TabPane tabs = new TabPane();

    /**
     * Creates the screen.
     *
     * @param screens manager used to navigate
     */
    public LeaderboardScreen(ScreenManager screens) {
        Label heading = new Label("Leaderboard");
        heading.getStyleClass().add(Theme.SUBTITLE_CLASS);
        List<RunRecord> runs = RunRecords.sampleRuns();

        TableView<RunRecord> top = runTable(true);
        top.getItems().setAll(runs.subList(0, Math.min(TOP_RUNS, runs.size())));

        TableView<RunRecord> history = runTable(false);
        ComboBox<String> profile = new ComboBox<>();
        ProfileStore.shared().list().forEach(p -> profile.getItems().add(p.name()));
        profile.setAccessibleText("Profile");
        profile.valueProperty().addListener((obs, old, name) ->
                history.getItems().setAll(runs.stream().filter(r -> r.profileName().equals(name)).toList()));
        history.setPlaceholder(new Label("No finished runs for this profile yet."));
        if (!profile.getItems().isEmpty()) {
            profile.getSelectionModel().selectFirst();
        }
        HBox pick = new HBox(10, new Label("Profile"), profile);
        pick.setAlignment(Pos.CENTER_LEFT);
        VBox historyBox = new VBox(10, pick, history);
        VBox.setVgrow(history, Priority.ALWAYS);
        historyBox.setPadding(new Insets(10, 0, 0, 0));

        TableView<HostStat> hosts = new TableView<>();
        hosts.getColumns().add(column("Host", HostStat::host));
        hosts.getColumns().add(column("Possessed", HostStat::possessions));
        hosts.getColumns().add(column("Lies caught", HostStat::liesCaught));
        hosts.getColumns().add(column("Deaths", HostStat::deaths));
        hosts.getItems().setAll(RunRecords.sampleHostStats());
        hosts.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        hosts.setAccessibleText("Statistics for each host");

        tabs.getTabs().addAll(new Tab("Top runs", top), new Tab("History", historyBox), new Tab("Hosts", hosts));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(tabs, Priority.ALWAYS);

        Label note = new Label("Sample records for now. Real runs appear once the game is connected to the server.");
        note.getStyleClass().add(Theme.HINT_CLASS);
        Button back = new Button("Back");
        back.setOnAction(e -> screens.back());

        root.setPadding(new Insets(32));
        root.getChildren().addAll(heading, tabs, note, back);
    }

    private static TableView<RunRecord> runTable(boolean withRank) {
        TableView<RunRecord> table = new TableView<>();
        if (withRank) {
            TableColumn<RunRecord, Number> rank = new TableColumn<>("#");
            rank.setCellValueFactory(cell ->
                    new ReadOnlyObjectWrapper<>(table.getItems().indexOf(cell.getValue()) + 1));
            rank.setSortable(false);
            table.getColumns().add(rank);
            table.getColumns().add(column("Profile", RunRecord::profileName));
        }
        table.getColumns().add(column("Score", RunRecord::score));
        table.getColumns().add(column("Floors", r -> r.victory() ? r.floorsCleared() + " (won)"
                : String.valueOf(r.floorsCleared())));
        table.getColumns().add(column("Seed", r -> SeedParser.format(r.seed())));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setAccessibleText(withRank ? "Top runs" : "Run history");
        return table;
    }

    private static <S, T> TableColumn<S, T> column(String name, Function<S, T> value) {
        TableColumn<S, T> col = new TableColumn<>(name);
        col.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(value.apply(cell.getValue())));
        return col;
    }

    @Override
    public Parent root() {
        return root;
    }

    @Override
    public String title() {
        return "Viscera | Leaderboard";
    }

    @Override
    public void onShow() {
        tabs.requestFocus();
    }
}
