package com.viscera.client.ui.screen;

import com.viscera.client.api.ApiClient;
import com.viscera.client.api.ApiExceptionHandler;
import com.viscera.client.api.ServerConnection;
import javafx.application.Platform;
import com.viscera.client.ui.Theme;
import com.viscera.client.ui.component.Page;
import com.viscera.client.ui.input.SeedParser;
import com.viscera.client.ui.state.AdminSession;
import com.viscera.client.ui.state.ContentValues;
import com.viscera.client.ui.state.ProfileStore;
import com.viscera.client.ui.state.ProfileStore.Profile;
import com.viscera.client.ui.state.RunRecords;
import com.viscera.client.ui.state.RunRecords.RunRecord;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Admin tools: log in, edit balance values with range checks, delete or
 * reset profiles, and delete run records. Works on local data until the
 * screen is connected to the server.
 */
public final class AdminScreen implements Screen {

    private final ScreenManager screens;
    private final ApiClient api = ServerConnection.client().orElse(null);
    private final AdminSession session = new AdminSession();
    private final ContentValues content = ContentValues.shared();
    private final ProfileStore profiles = ProfileStore.shared();
    private final StackPane contentHost = new StackPane();
    private final StackPane root;
    private final TextField username = new TextField();
    private final PasswordField password = new PasswordField();
    private final Label loginMessage = new Label();
    private final Map<String, TextField> fields = new LinkedHashMap<>();
    private final Map<String, Label> fieldErrors = new LinkedHashMap<>();
    private final Label contentMessage = new Label();
    private final ListView<Profile> profileList = new ListView<>();
    private final ListView<RunRecord> runList = new ListView<>();
    private final Label recordMessage = new Label();

    /**
     * Creates the screen, starting at the login form.
     *
     * @param screens manager used to navigate
     */
    public AdminScreen(ScreenManager screens) {
        this.screens = screens;
        root = Page.backdrop(contentHost);
        showLogin();
    }

    // -------------------------------------------------------------- login

    private void showLogin() {
        Label small = new Label("OPERATOR");
        small.getStyleClass().add(Theme.EYEBROW_CLASS);
        Label heading = new Label("Admin login");
        heading.getStyleClass().add(Theme.SCREEN_TITLE_CLASS);
        Label what = new Label("Balance values, profiles and run records. For whoever runs the game, not for play.");
        what.getStyleClass().add(Theme.DIM_CLASS);
        what.setWrapText(true);
        username.setPromptText("Username");
        username.setAccessibleText("Admin username");
        password.setPromptText("Password");
        password.setAccessibleText("Admin password");
        password.setOnAction(e -> tryLogin());
        Button login = Page.primary("Log in");
        login.setDefaultButton(true);
        login.setMaxWidth(Double.MAX_VALUE);
        login.setPrefHeight(42);
        login.setOnAction(e -> tryLogin());
        Button back = new Button("←  Back to menu");
        back.getStyleClass().add(Theme.GHOST_CLASS);
        back.setOnAction(e -> screens.back());
        loginMessage.getStyleClass().add(Theme.ERROR_CLASS);
        loginMessage.setWrapText(true);
        Label note = new Label(api != null
                ? "Admin accounts are checked by the game server."
                : "The game server isn't running. Offline practice login: admin / admin");
        note.getStyleClass().add(Theme.HINT_CLASS);
        note.setWrapText(true);
        VBox loginFields = new VBox(6, fieldLabel("Username"), username, fieldLabel("Password"), password);
        VBox.setMargin(loginFields.getChildren().get(2), new Insets(8, 0, 0, 0));
        VBox form = new VBox(14, small, heading, what, Page.rule(), loginFields, login, loginMessage, note);
        VBox.setMargin(small, new Insets(0, 0, -10, 0));
        form.getStyleClass().add(Theme.CARD_CLASS);
        form.setPadding(new Insets(32));
        form.setMaxWidth(440);
        form.setMaxHeight(Region.USE_PREF_SIZE);
        VBox page = new VBox(16, form, back);
        page.setPadding(new Insets(32));
        page.setAlignment(Pos.CENTER);
        setContent(page);
        username.requestFocus();
    }

    private void setContent(Node node) {
        contentHost.getChildren().setAll(node);
    }

    private static Label fieldLabel(String text) {
        Label l = new Label(text);
        l.getStyleClass().add(Theme.DIM_CLASS);
        return l;
    }

    private void tryLogin() {
        if (api != null) {
            String user = username.getText() == null ? "" : username.getText().trim();
            String pass = password.getText();
            password.clear();
            loginMessage.setText("Checking...");
            api.adminLogin(user, pass).whenComplete((token, error) -> Platform.runLater(() -> {
                if (error != null) {
                    loginMessage.setText("⚠ " + ApiExceptionHandler.friendlyMessage(error));
                } else {
                    loginMessage.setText("");
                    setContent(new ServerAdminPanel(api, this::showLogin, screens::back).root());
                }
            }));
            return;
        }
        String error = session.login(username.getText(), password.getText().toCharArray());
        password.clear();
        if (error != null) {
            loginMessage.setText("⚠ " + error);
            return;
        }
        loginMessage.setText("");
        showTools();
    }

    // -------------------------------------------------------------- tools

    private void showTools() {
        Label eyebrow = new Label("OPERATOR");
        eyebrow.getStyleClass().add(Theme.EYEBROW_CLASS);
        Label heading = new Label("Admin console");
        heading.getStyleClass().add(Theme.SCREEN_TITLE_CLASS);
        VBox titles = new VBox(2, eyebrow, heading);

        Button logout = new Button("Log out");
        logout.setOnAction(e -> {
            session.logout();
            showLogin();
        });
        Button back = new Button("←  Back to menu");
        back.getStyleClass().add(Theme.GHOST_CLASS);
        back.setOnAction(e -> {
            session.logout();
            screens.back();
        });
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

        VBox column = new VBox(18, top, Page.rule(), card);
        column.setMaxWidth(Page.CONTENT_WIDTH);
        column.setPadding(new Insets(28, 40, 28, 40));
        setContent(column);
    }

    private Parent contentTab() {
        var entries = ContentValues.entries();
        int split = (entries.size() + 1) / 2;
        GridPane leftGrid = balanceGrid();
        GridPane rightGrid = balanceGrid();
        for (int i = 0; i < entries.size(); i++) {
            ContentValues.Entry entry = entries.get(i);
            Label label = new Label(entry.label());
            label.setStyle("-fx-font-weight: bold; -fx-font-size: 13.5px;");
            TextField field = new TextField(String.valueOf(content.get(entry.key())));
            field.setPrefColumnCount(5);
            field.setAccessibleText(entry.label());
            Label range = new Label(entry.min() + "–" + entry.max() + " (def " + entry.defaultValue() + ")");
            range.getStyleClass().add(Theme.HINT_CLASS);
            Label error = new Label();
            error.getStyleClass().add(Theme.ERROR_CLASS);
            fields.put(entry.key(), field);
            fieldErrors.put(entry.key(), error);

            VBox meta = new VBox(2, field, error);
            GridPane target = i < split ? leftGrid : rightGrid;
            int row = i < split ? i : i - split;
            target.addRow(row, label, meta, range);
        }
        HBox columns = new HBox(28, leftGrid, rightGrid);
        HBox.setHgrow(leftGrid, Priority.ALWAYS);
        HBox.setHgrow(rightGrid, Priority.ALWAYS);
        columns.setPadding(new Insets(12, 6, 8, 4));

        ScrollPane scroll = new ScrollPane(columns);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        Button save = Page.primary("Save values");
        save.setOnAction(e -> saveContent());
        Button reset = new Button("Reset to GDD defaults");
        reset.setOnAction(e -> {
            content.resetToDefaults();
            reloadContent();
            contentMessage.setText("Values reset to the GDD defaults.");
        });
        contentMessage.setWrapText(true);
        contentMessage.getStyleClass().add(Theme.DIM_CLASS);
        HBox bar = new HBox(12, save, reset, contentMessage);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(10, 4, 0, 4));

        return new VBox(8, scroll, Page.rule(), bar);
    }

    private static GridPane balanceGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(8);
        grid.getColumnConstraints().addAll(new ColumnConstraints(185), new ColumnConstraints(82),
                new ColumnConstraints(140));
        return grid;
    }

    private void saveContent() {
        Map<String, String> typed = new LinkedHashMap<>();
        fields.forEach((key, field) -> typed.put(key, field.getText()));
        Map<String, String> errors = content.update(typed);
        fieldErrors.forEach((key, label) -> label.setText(errors.containsKey(key) ? "⚠ " + errors.get(key) : ""));
        contentMessage.setText(errors.isEmpty() ? "Saved."
                : "⚠ Nothing was saved. Fix the " + errors.size() + " value(s) marked above.");
    }

    private void reloadContent() {
        fields.forEach((key, field) -> field.setText(String.valueOf(content.get(key))));
        fieldErrors.values().forEach(label -> label.setText(""));
    }

    private Parent profilesTab() {
        profileList.setCellFactory(v -> new ListCell<>() {
            @Override
            protected void updateItem(Profile p, boolean empty) {
                super.updateItem(p, empty);
                if (empty || p == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                Label name = new Label(p.name());
                name.setStyle("-fx-font-weight: bold; -fx-text-fill: #F2ECE8;");
                Label meta = new Label("Runs " + p.runsPlayed() + "  ·  Best " + p.bestScore());
                meta.getStyleClass().add(Theme.HINT_CLASS);
                Region gap = new Region();
                HBox.setHgrow(gap, Priority.ALWAYS);
                HBox row = new HBox(12, name, gap, meta);
                row.setAlignment(Pos.CENTER_LEFT);
                setText(null);
                setGraphic(row);
            }
        });
        profileList.setAccessibleText("Profiles");
        profileList.setPlaceholder(Page.emptyState("No profiles yet.", "Created profiles appear here."));
        Button reset = new Button("Reset records");
        reset.setOnAction(e -> withSelected(profileList, p -> confirm("Reset " + p.name()
                + "'s runs and scores? The profile itself is kept.", "Reset", () -> {
                    profiles.resetRecords(p.id());
                    RunRecords.deleteRunsOf(p.name());
                    reloadRecords("Records of " + p.name() + " were reset.");
                })));
        Button delete = Page.danger("Delete profile");
        delete.setOnAction(e -> withSelected(profileList, p -> confirm("Delete " + p.name()
                + " and all its runs? This can't be undone.", "Delete", () -> {
                    profiles.delete(p.id());
                    RunRecords.deleteRunsOf(p.name());
                    reloadRecords(p.name() + " was deleted.");
                })));
        VBox box = new VBox(12, profileList, new HBox(10, reset, delete));
        box.setPadding(new Insets(12, 0, 0, 0));
        VBox.setVgrow(profileList, Priority.ALWAYS);
        reloadRecords(null);
        return box;
    }

    private Parent runsTab() {
        runList.setCellFactory(v -> new ListCell<>() {
            @Override
            protected void updateItem(RunRecord r, boolean empty) {
                super.updateItem(r, empty);
                if (empty || r == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                Label who = new Label(r.profileName());
                who.setStyle("-fx-font-weight: bold; -fx-text-fill: #F2ECE8;");
                Label score = new Label(r.score() + " pts");
                score.setStyle("-fx-font-weight: bold; -fx-text-fill: " + Theme.SHIMMER + ";");
                Label detail = new Label("Floors " + r.floorsCleared() + (r.victory() ? " (won)" : "")
                        + "  ·  Seed " + SeedParser.format(r.seed()));
                detail.getStyleClass().add(Theme.HINT_CLASS);
                Region gap = new Region();
                HBox.setHgrow(gap, Priority.ALWAYS);
                HBox row = new HBox(14, who, score, gap, detail);
                row.setAlignment(Pos.CENTER_LEFT);
                setText(null);
                setGraphic(row);
            }
        });
        runList.setAccessibleText("Run records");
        runList.setPlaceholder(Page.emptyState("No finished runs yet.", "Completed runs appear here."));
        Button delete = Page.danger("Delete run");
        delete.setOnAction(e -> withSelected(runList, r -> confirm("Delete this run by " + r.profileName()
                + " (" + r.score() + " points)?", "Delete", () -> {
                    RunRecords.deleteRun(r);
                    reloadRecords("The run was deleted.");
                })));
        recordMessage.setWrapText(true);
        recordMessage.getStyleClass().add(Theme.DIM_CLASS);
        VBox box = new VBox(12, runList, delete, recordMessage);
        box.setPadding(new Insets(12, 0, 0, 0));
        VBox.setVgrow(runList, Priority.ALWAYS);
        return box;
    }

    private void reloadRecords(String message) {
        profileList.getItems().setAll(profiles.list());
        runList.getItems().setAll(RunRecords.runs());
        recordMessage.setText(message == null ? "" : message);
    }

    private static <T> void withSelected(ListView<T> list, Consumer<T> action) {
        T item = list.getSelectionModel().getSelectedItem();
        if (item != null) {
            action.accept(item);
        }
    }

    private static void confirm(String question, String okText, Runnable onOk) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, question, ButtonType.CANCEL, ButtonType.OK);
        alert.setTitle("Please confirm");
        alert.setHeaderText(null);
        alert.getDialogPane().getStylesheets().add(Theme.stylesheet());
        Button ok = (Button) alert.getDialogPane().lookupButton(ButtonType.OK);
        ok.setText(okText);
        ok.setDefaultButton(false);
        ((Button) alert.getDialogPane().lookupButton(ButtonType.CANCEL)).setDefaultButton(true);
        alert.showAndWait().filter(b -> b == ButtonType.OK).ifPresent(b -> onOk.run());
    }

    @Override
    public Parent root() {
        return root;
    }

    @Override
    public String title() {
        return "Viscera | Admin";
    }

    @Override
    public void onShow() {
        if (!session.isLoggedIn()) {
            username.requestFocus();
        }
    }

    @Override
    public void onHide() {
        password.clear();
    }
}
