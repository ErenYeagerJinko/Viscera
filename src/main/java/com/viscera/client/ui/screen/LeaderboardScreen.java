package com.viscera.client.ui.screen;

import com.viscera.api.dto.LeaderboardEntryDto;
import com.viscera.api.dto.ProfileDto;
import com.viscera.client.api.ApiClient;
import com.viscera.client.api.ApiExceptionHandler;
import com.viscera.client.api.ServerConnection;
import com.viscera.client.ui.Theme;
import com.viscera.client.ui.component.Page;
import com.viscera.client.ui.input.SeedParser;
import com.viscera.client.ui.state.ProfileStore;
import com.viscera.client.ui.state.RunRecords;
import com.viscera.client.ui.state.RunRecords.HostStat;
import com.viscera.client.ui.state.RunRecords.RunRecord;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Top runs, one profile's history and per-host statistics, in three tabs.
 * Reads from the game server when it is running, otherwise shows sample
 * records.
 */
public final class LeaderboardScreen implements Screen {

    /** How many runs the top list shows. */
    public static final int TOP_RUNS = 10;

    /**
     * One row of the host table: the host and up to four values.
     *
     * @param host   host name
     * @param values values for the other columns, already formatted
     */
    record HostRow(String host, List<String> values) {
    }

    private final Page root;
    private final TabPane tabs = new TabPane();
    private final TableView<RunRecord> top = runTable(true);
    private final TableView<RunRecord> history = runTable(false);
    private final ComboBox<String> profile = new ComboBox<>();
    private final Map<String, String> profileIds = new LinkedHashMap<>();
    private final TableView<HostRow> hosts = new TableView<>();
    private final Label status = new Label();

    /**
     * Creates the screen.
     *
     * @param screens manager used to navigate
     */
    public LeaderboardScreen(ScreenManager screens) {
        root = new Page("Compete", "Leaderboard", "The best runs on this machine, each profile's history,"
                + " and how every host has fared.", screens::back);

        profile.setAccessibleText("Profile");
        history.setPlaceholder(empty("No finished runs for this profile yet.",
                "Runs appear here once they end, won or lost."));
        top.setPlaceholder(empty("No finished runs yet.",
                "Finish a run and its score lands here. Same seed, same floors: try to beat it."));
        Label pickLabel = new Label("Profile");
        pickLabel.getStyleClass().add(Theme.DIM_CLASS);
        HBox pick = new HBox(10, pickLabel, profile);
        pick.setAlignment(Pos.CENTER_LEFT);
        VBox historyBox = new VBox(10, pick, history);
        VBox.setVgrow(history, Priority.ALWAYS);
        historyBox.setPadding(new Insets(10, 0, 0, 0));

        hosts.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        hosts.setAccessibleText("Statistics for each host");
        hosts.setPlaceholder(empty("No hosts have been possessed yet.", "Every body you take over is counted here."));

        tabs.getTabs().addAll(new Tab("Top runs", top), new Tab("History", historyBox), new Tab("Hosts", hosts));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(tabs, Priority.ALWAYS);

        status.setWrapText(true);
        status.getStyleClass().add(Theme.HINT_CLASS);

        VBox card = Page.card(8, tabs);
        card.setPadding(new Insets(12, 18, 18, 18));
        root.body(card).footer(status);

        ServerConnection.client().ifPresentOrElse(this::loadFromServer, this::loadSamples);
    }

    // -------------------------------------------------------------- server

    private void loadFromServer(ApiClient api) {
        status.setText("Runs recorded by the game server.");
        api.leaderboard(TOP_RUNS).whenComplete((runs, error) -> onFx(() -> {
            if (error != null) {
                status.setText("⚠ " + ApiExceptionHandler.friendlyMessage(error));
            } else {
                top.getItems().setAll(runs.stream().map(LeaderboardScreen::toRecord).toList());
            }
        }));
        api.listProfiles().whenComplete((list, error) -> onFx(() -> {
            if (error == null) {
                profileIds.clear();
                for (ProfileDto p : list) {
                    profileIds.put(p.getUsername(), p.getPlayerId());
                }
                profile.getItems().setAll(profileIds.keySet());
                profile.valueProperty().addListener((obs, old, name) -> {
                    String id = profileIds.get(name);
                    if (id != null) {
                        api.history(id).whenComplete((runs, err) -> onFx(() -> history.getItems().setAll(
                                err == null ? runs.stream().map(LeaderboardScreen::toRecord).toList() : List.of())));
                    }
                });
                if (!profile.getItems().isEmpty()) {
                    profile.getSelectionModel().selectFirst();
                }
            }
        }));
        api.hostStats().whenComplete((stats, error) -> onFx(() -> {
            if (error == null) {
                showServerHosts(stats);
            }
        }));
    }

    static RunRecord toRecord(LeaderboardEntryDto e) {
        return new RunRecord(e.getUsername() == null ? "Guest" : e.getUsername(), e.getTotalScore(), e.getSeed(),
                e.getFloorsCleared(), e.isCompleted());
    }

    /**
     * Turns the server's host statistics into table rows.
     *
     * @param stats the map from the stats route
     * @return one row per host, in the server's order
     */
    @SuppressWarnings("unchecked")
    static List<HostRow> hostRows(Map<String, Object> stats) {
        List<HostRow> rows = new ArrayList<>();
        Object breakdown = stats == null ? null : stats.get("hosts");
        if (breakdown instanceof Map<?, ?> byHost) {
            for (Map.Entry<?, ?> entry : byHost.entrySet()) {
                Map<String, Object> data = entry.getValue() instanceof Map<?, ?> m
                        ? (Map<String, Object>) m : Map.of();
                rows.add(new HostRow(String.valueOf(entry.getKey()), List.of(
                        text(data.get("totalPossessions")), text(data.get("avgTurnsHeld")),
                        text(data.get("totalEjections")), text(data.get("pickRatePercentage")) + "%")));
            }
        }
        return rows;
    }

    private void showServerHosts(Map<String, Object> stats) {
        hosts.getColumns().clear();
        hosts.getColumns().add(column("Host", HostRow::host));
        String[] names = {"Possessions", "Avg turns held", "Ejections", "Pick rate"};
        for (int i = 0; i < names.length; i++) {
            int index = i;
            hosts.getColumns().add(column(names[i], row -> row.values().get(index)));
        }
        hosts.getItems().setAll(hostRows(stats));
    }

    // -------------------------------------------------------------- samples

    private void loadSamples() {
        status.setText("The game server isn't running, so these are sample records.");
        List<RunRecord> runs = RunRecords.runs();
        top.getItems().setAll(runs.subList(0, Math.min(TOP_RUNS, runs.size())));
        ProfileStore.shared().list().forEach(p -> profile.getItems().add(p.name()));
        profile.valueProperty().addListener((obs, old, name) ->
                history.getItems().setAll(runs.stream().filter(r -> r.profileName().equals(name)).toList()));
        if (!profile.getItems().isEmpty()) {
            profile.getSelectionModel().selectFirst();
        }
        hosts.getColumns().clear();
        hosts.getColumns().add(column("Host", HostRow::host));
        String[] names = {"Possessed", "Lies caught", "Deaths"};
        for (int i = 0; i < names.length; i++) {
            int index = i;
            hosts.getColumns().add(column(names[i], row -> row.values().get(index)));
        }
        for (HostStat s : RunRecords.sampleHostStats()) {
            hosts.getItems().add(new HostRow(s.host(), List.of(String.valueOf(s.possessions()),
                    String.valueOf(s.liesCaught()), String.valueOf(s.deaths()))));
        }
    }

    // -------------------------------------------------------------- tables

    private static TableView<RunRecord> runTable(boolean withRank) {
        TableView<RunRecord> table = new TableView<>();
        if (withRank) {
            TableColumn<RunRecord, Number> rank = new TableColumn<>("#");
            rank.setCellValueFactory(cell ->
                    new ReadOnlyObjectWrapper<>(table.getItems().indexOf(cell.getValue()) + 1));
            rank.setSortable(false);
            rank.setMaxWidth(70);
            rank.setMinWidth(56);
            rank.setCellFactory(c -> new javafx.scene.control.TableCell<>() {
                @Override
                protected void updateItem(Number n, boolean empty) {
                    super.updateItem(n, empty);
                    setText(empty || n == null ? null : String.valueOf(n));
                    setStyle(empty || n == null ? "" : "-fx-font-weight: bold; -fx-text-fill: " + podium(n.intValue()) + ";");
                }
            });
            table.getColumns().add(rank);
            table.getColumns().add(column("Profile", RunRecord::profileName));
        }
        TableColumn<RunRecord, Long> score = column("Score", RunRecord::score);
        score.setMaxWidth(170);
        score.setMinWidth(110);
        score.setCellFactory(c -> new javafx.scene.control.TableCell<>() {
            @Override
            protected void updateItem(Long val, boolean empty) {
                super.updateItem(val, empty);
                if (empty || val == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(String.format("%,d", val));
                    setStyle("-fx-font-weight: bold; -fx-text-fill: #F2ECE8;");
                }
            }
        });
        table.getColumns().add(score);
        TableColumn<RunRecord, RunRecord> floors = column("Floors", r -> r);
        floors.setMaxWidth(190);
        floors.setMinWidth(130);
        floors.setCellFactory(c -> new javafx.scene.control.TableCell<>() {
            @Override
            protected void updateItem(RunRecord r, boolean empty) {
                super.updateItem(r, empty);
                if (empty || r == null) {
                    setText(null);
                    setStyle("");
                } else if (r.victory()) {
                    setText(r.floorsCleared() + " · Victory");
                    setStyle("-fx-font-weight: bold; -fx-text-fill: " + Theme.SHIMMER + ";");
                } else {
                    setText(r.floorsCleared() + (r.floorsCleared() == 1 ? " floor" : " floors"));
                    setStyle("-fx-text-fill: " + Theme.TEXT_DIM + ";");
                }
            }
        });
        table.getColumns().add(floors);
        TableColumn<RunRecord, String> seedCol = column("Seed", r -> SeedParser.format(r.seed()));
        seedCol.setMaxWidth(170);
        seedCol.setMinWidth(120);
        seedCol.setCellFactory(c -> new javafx.scene.control.TableCell<>() {
            @Override
            protected void updateItem(String val, boolean empty) {
                super.updateItem(val, empty);
                setText(empty || val == null ? null : val);
                setStyle(empty || val == null ? "" : "-fx-text-fill: " + Theme.TEXT_MUTED + ";");
            }
        });
        table.getColumns().add(seedCol);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setAccessibleText(withRank ? "Top runs" : "Run history");
        return table;
    }

    /** Gold, silver and bronze for the top three; everyone else in the normal text colour. */
    static String podium(int rank) {
        return switch (rank) {
            case 1 -> Theme.PARASITE;
            case 2 -> "#C9C4D1";
            case 3 -> "#D08A5C";
            default -> Theme.TEXT_MUTED;
        };
    }

    /** What an empty table says: what is missing, and how to fill it. */
    private static VBox empty(String what, String how) {
        return Page.emptyState(what, how);
    }

    private static <S, T> TableColumn<S, T> column(String name, Function<S, T> value) {
        TableColumn<S, T> col = new TableColumn<>(name);
        col.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(value.apply(cell.getValue())));
        return col;
    }

    private static String text(Object value) {
        return value == null ? "-" : String.valueOf(value);
    }

    private static void onFx(Runnable action) {
        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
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
