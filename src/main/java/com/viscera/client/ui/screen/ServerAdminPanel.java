package com.viscera.client.ui.screen;

import com.viscera.api.dto.ContentUpdateDto;
import com.viscera.api.dto.LeaderboardEntryDto;
import com.viscera.api.dto.ProfileDto;
import com.viscera.client.api.ApiClient;
import com.viscera.client.api.ApiExceptionHandler;
import com.viscera.client.ui.Theme;
import com.viscera.client.ui.component.Page;
import com.viscera.client.ui.input.SeedParser;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * The admin tools when the game server is running: balance values, profile
 * deletion and removal of invalid runs, all through the admin routes.
 */
final class ServerAdminPanel {

    /** Highest base life or cost the editor accepts. */
    static final int MAX_VALUE = 999;

    private final ApiClient api;
    private final Runnable onLeave;
    private final VBox root = new VBox(18);
    private final GridPane contentGrid = new GridPane();
    private final Label contentMessage = new Label();
    private final ListView<ProfileDto> profileList = new ListView<>();
    private final ListView<LeaderboardEntryDto> runList = new ListView<>();
    private final Label recordMessage = new Label();

    /**
     * Builds the panel and starts loading its data.
     *
     * @param api     client, already logged in as admin
     * @param onLeave called after logging out (to show the login form again)
     * @param onBack  called after logging out with Back (to leave the screen)
     */
    ServerAdminPanel(ApiClient api, Runnable onLeave, Runnable onBack) {
        this.api = api;
        this.onLeave = onLeave;
        Label eyebrow = new Label("OPERATOR");
        eyebrow.getStyleClass().add(Theme.EYEBROW_CLASS);
        Label heading = new Label("Admin console");
        heading.getStyleClass().add(Theme.SCREEN_TITLE_CLASS);
        VBox titles = new VBox(2, eyebrow, heading);

        Button logout = new Button("Log out");
        logout.setOnAction(e -> leave(onLeave));
        Button back = new Button("←  Back to menu");
        back.getStyleClass().add(Theme.GHOST_CLASS);
        back.setOnAction(e -> leave(onBack));
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox top = new HBox(10, titles, gap, logout, back);
        top.setAlignment(Pos.CENTER_LEFT);

        TabPane tabs = new TabPane(new Tab("Balance values", contentTab()), new Tab("Profiles", profilesTab()),
                new Tab("Run records", runsTab()));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        VBox.setVgrow(tabs, Priority.ALWAYS);

        VBox card = Page.card(8, tabs);
        card.setPadding(new Insets(14, 18, 18, 18));
        VBox.setVgrow(card, Priority.ALWAYS);

        root.setMaxWidth(Page.CONTENT_WIDTH);
        root.setPadding(new Insets(28, 40, 28, 40));
        root.getChildren().addAll(top, Page.rule(), card);
        loadContent();
        loadRecords(null);
    }

    Parent root() {
        return root;
    }

    private void leave(Runnable then) {
        api.adminLogout().whenComplete((done, error) -> onFx(then));
    }

    // -------------------------------------------------------------- content

    private Parent contentTab() {
        contentGrid.setHgap(10);
        contentGrid.setVgap(6);
        contentMessage.setWrapText(true);
        contentMessage.getStyleClass().add(Theme.DIM_CLASS);
        Label help = new Label("Change a row and press Save. Life and cost are whole numbers from 0 to " + MAX_VALUE
                + ", cooldown 0 to 99, accuracy 0 to 1.");
        help.setWrapText(true);
        help.getStyleClass().add(Theme.HINT_CLASS);
        VBox box = new VBox(12, contentGrid);
        box.setPadding(new Insets(12, 4, 8, 4));
        ScrollPane scroll = new ScrollPane(box);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        return new VBox(10, help, scroll, Page.rule(), contentMessage);
    }

    private void loadContent() {
        api.getContent().whenComplete((list, error) -> onFx(() -> {
            if (error != null) {
                contentMessage.setText("⚠ " + friendly(error));
            } else {
                showContent(list);
            }
        }));
    }

    private void showContent(List<ContentUpdateDto> list) {
        contentGrid.getChildren().clear();
        String[] headers = {"Name", "Base life", "Cooldown", "Accuracy", "Cost", ""};
        for (int i = 0; i < headers.length; i++) {
            Label h = new Label(headers[i]);
            h.setStyle("-fx-font-weight: bold;");
            contentGrid.add(h, i, 0);
        }
        int row = 1;
        for (ContentUpdateDto c : list) {
            TextField hp = field(String.valueOf(c.getBaseHp()), c.getName() + " base life");
            TextField cd = field(String.valueOf(c.getCooldown()), c.getName() + " cooldown");
            TextField acc = field(String.valueOf(c.getAccuracy()), c.getName() + " accuracy");
            TextField cost = field(String.valueOf(c.getCost()), c.getName() + " cost");
            Button save = new Button("Save");
            save.setAccessibleText("Save " + c.getName());
            save.setOnAction(e -> {
                String error = validate(hp.getText(), cd.getText(), acc.getText(), cost.getText());
                if (error != null) {
                    contentMessage.setText("⚠ " + c.getName() + ": " + error);
                    return;
                }
                ContentUpdateDto update = parse(c.getName(), hp.getText(), cd.getText(), acc.getText(), cost.getText());
                api.updateContent(update).whenComplete((all, err) -> onFx(() -> {
                    if (err != null) {
                        contentMessage.setText("⚠ " + friendly(err));
                    } else {
                        contentMessage.setText("Saved " + c.getName() + ".");
                        showContent(all);
                    }
                }));
            });
            contentGrid.addRow(row++, new Label(c.getName()), hp, cd, acc, cost, save);
        }
    }

    private static TextField field(String value, String name) {
        TextField f = new TextField(value);
        f.setPrefColumnCount(5);
        f.setAccessibleText(name);
        return f;
    }

    /**
     * Checks one row before it is sent.
     *
     * @return a message for the admin, or {@code null} when the row is valid
     */
    static String validate(String baseHp, String cooldown, String accuracy, String cost) {
        String hp = wholeNumber(baseHp, "Base life", MAX_VALUE);
        if (hp != null) {
            return hp;
        }
        String cd = wholeNumber(cooldown, "Cooldown", 99);
        if (cd != null) {
            return cd;
        }
        try {
            double a = Double.parseDouble(accuracy.trim());
            if (a < 0 || a > 1 || Double.isNaN(a)) {
                return "Accuracy must be between 0 and 1.";
            }
        } catch (NumberFormatException e) {
            return "Accuracy must be a number such as 0.75.";
        }
        return wholeNumber(cost, "Cost", MAX_VALUE);
    }

    static ContentUpdateDto parse(String name, String baseHp, String cooldown, String accuracy, String cost) {
        return new ContentUpdateDto(name, Integer.parseInt(baseHp.trim()), Integer.parseInt(cooldown.trim()),
                Double.parseDouble(accuracy.trim()), Integer.parseInt(cost.trim()));
    }

    private static String wholeNumber(String text, String label, int max) {
        try {
            int v = Integer.parseInt(text.trim());
            return v < 0 || v > max ? label + " must be between 0 and " + max + "." : null;
        } catch (NumberFormatException e) {
            return label + " must be a whole number.";
        }
    }

    // -------------------------------------------------------------- records

    private Parent profilesTab() {
        profileList.setCellFactory(cells(p -> p.getUsername()));
        profileList.setAccessibleText("Profiles");
        profileList.setPlaceholder(Page.emptyState("No profiles yet.", "Registered profiles appear here."));
        Button delete = Page.danger("Delete profile");
        delete.setOnAction(e -> {
            ProfileDto p = profileList.getSelectionModel().getSelectedItem();
            if (p != null && confirm("Delete " + p.getUsername() + " and all its runs? This can't be undone.")) {
                api.adminDeleteProfile(p.getPlayerId()).whenComplete((done, err) -> onFx(() ->
                        loadRecords(err == null ? p.getUsername() + " was deleted." : "⚠ " + friendly(err))));
            }
        });
        VBox box = new VBox(12, profileList, delete);
        VBox.setVgrow(profileList, Priority.ALWAYS);
        box.setPadding(new Insets(12, 0, 0, 0));
        return box;
    }

    private Parent runsTab() {
        runList.setCellFactory(cells(r -> (r.getUsername() == null ? "Guest" : r.getUsername()) + "   ·   "
                + r.getTotalScore() + " points   ·   floors " + r.getFloorsCleared() + "   ·   seed "
                + SeedParser.format(r.getSeed())));
        runList.setAccessibleText("Run records");
        runList.setPlaceholder(Page.emptyState("No finished runs yet.", "Completed runs appear here."));
        Button delete = Page.danger("Delete run");
        delete.setOnAction(e -> {
            LeaderboardEntryDto r = runList.getSelectionModel().getSelectedItem();
            if (r != null && confirm("Remove this run (" + r.getTotalScore() + " points) from the records?")) {
                api.adminDeleteRun(r.getRunId()).whenComplete((done, err) -> onFx(() ->
                        loadRecords(err == null ? "The run was removed." : "⚠ " + friendly(err))));
            }
        });
        recordMessage.setWrapText(true);
        recordMessage.getStyleClass().add(Theme.DIM_CLASS);
        VBox box = new VBox(12, runList, delete, recordMessage);
        VBox.setVgrow(runList, Priority.ALWAYS);
        box.setPadding(new Insets(12, 0, 0, 0));
        return box;
    }

    private void loadRecords(String message) {
        recordMessage.setText(message == null ? "" : message);
        api.listProfiles().whenComplete((list, err) -> onFx(() -> {
            if (err == null) {
                profileList.getItems().setAll(list);
            }
        }));
        api.leaderboard(100).whenComplete((list, err) -> onFx(() -> {
            if (err == null) {
                runList.getItems().setAll(list);
            }
        }));
    }

    // -------------------------------------------------------------- helpers

    private static <T> javafx.util.Callback<ListView<T>, ListCell<T>> cells(Function<T, String> text) {
        return v -> new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : text.apply(item));
            }
        };
    }

    private static boolean confirm(String question) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, question, ButtonType.CANCEL, ButtonType.OK);
        alert.setTitle("Please confirm");
        alert.setHeaderText(null);
        alert.getDialogPane().getStylesheets().add(Theme.stylesheet());
        Button ok = (Button) alert.getDialogPane().lookupButton(ButtonType.OK);
        ok.setText("Delete");
        ok.setDefaultButton(false);
        ((Button) alert.getDialogPane().lookupButton(ButtonType.CANCEL)).setDefaultButton(true);
        return alert.showAndWait().filter(b -> b == ButtonType.OK).isPresent();
    }

    private String friendly(Throwable error) {
        String message = ApiExceptionHandler.friendlyMessage(error);
        if (message.toLowerCase(Locale.ROOT).contains("log in")) {
            onFx(onLeave); // session ended on the server: back to the login form
        }
        return message;
    }

    private static void onFx(Runnable action) {
        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
    }
}
