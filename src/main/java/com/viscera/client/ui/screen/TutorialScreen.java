package com.viscera.client.ui.screen;

import com.viscera.client.ui.Theme;
import com.viscera.client.ui.state.ClientSettings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Explains the rules one page at a time. Left/Right arrows or the buttons
 * turn the pages, Esc goes back to the menu.
 */
public final class TutorialScreen implements Screen {

    private final VBox root = new VBox(18);
    private final Label pageTitle = new Label();
    private final Label body = new Label();
    private final Label counter = new Label();
    private final Button previous = new Button("Previous");
    private final Button next = new Button("Next");
    private final List<TutorialPages.Page> pages;
    private final ScreenManager screens;
    private int index;

    /**
     * Creates the screen.
     *
     * @param screens manager used to navigate
     */
    public TutorialScreen(ScreenManager screens) {
        this.screens = screens;
        this.pages = TutorialPages.pages(ClientSettings.shared().keys());

        Label heading = new Label("How to play");
        heading.getStyleClass().add(Theme.SUBTITLE_CLASS);
        pageTitle.setStyle("-fx-font-size: 26px; -fx-font-weight: bold;");
        pageTitle.setWrapText(true);
        body.setWrapText(true);
        body.setStyle("-fx-font-size: 17px; -fx-line-spacing: 4px;");
        body.setMaxWidth(720);
        VBox.setVgrow(body, Priority.ALWAYS);

        previous.setOnAction(e -> show(index - 1));
        next.setOnAction(e -> {
            if (index == pages.size() - 1) {
                screens.back();
            } else {
                show(index + 1);
            }
        });
        Button menu = new Button("Main menu");
        menu.setOnAction(e -> screens.back());
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox nav = new HBox(12, previous, counter, next, gap, menu);
        nav.setAlignment(Pos.CENTER_LEFT);
        nav.setMaxWidth(720);

        Label hint = new Label("Left and Right arrows turn the page. Esc returns to the menu.");
        hint.getStyleClass().add(Theme.HINT_CLASS);

        root.setPadding(new Insets(48));
        root.setAlignment(Pos.TOP_CENTER);
        root.getChildren().addAll(heading, pageTitle, body, nav, hint);
        root.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.RIGHT) {
                show(index + 1);
                e.consume();
            } else if (e.getCode() == KeyCode.LEFT) {
                show(index - 1);
                e.consume();
            }
        });
        show(0);
    }

    private void show(int page) {
        if (page < 0 || page >= pages.size()) {
            return;
        }
        index = page;
        TutorialPages.Page p = pages.get(page);
        pageTitle.setText(p.title());
        body.setText(p.body());
        counter.setText((page + 1) + " / " + pages.size());
        previous.setDisable(page == 0);
        next.setText(page == pages.size() - 1 ? "Done" : "Next");
        root.setAccessibleText("Tutorial page " + (page + 1) + " of " + pages.size() + ": " + p.title());
    }

    @Override
    public Parent root() {
        return root;
    }

    @Override
    public String title() {
        return "Viscera | How to play";
    }

    @Override
    public void onShow() {
        next.requestFocus();
    }
}
