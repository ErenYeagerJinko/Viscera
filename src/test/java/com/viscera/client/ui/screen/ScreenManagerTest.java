package com.viscera.client.ui.screen;

import javafx.scene.Parent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScreenManagerTest {

    /** Screen without any JavaFX nodes, so no toolkit is needed. */
    private static final class FakeScreen implements Screen {
        final String name;
        final List<String> log;

        FakeScreen(String name, List<String> log) {
            this.name = name;
            this.log = log;
        }

        @Override
        public Parent root() {
            return null;
        }

        @Override
        public String title() {
            return name;
        }

        @Override
        public void onShow() {
            log.add("show " + name);
        }

        @Override
        public void onHide() {
            log.add("hide " + name);
        }
    }

    private final List<String> log = new ArrayList<>();
    private final List<String> titles = new ArrayList<>();
    private ScreenManager manager;

    @BeforeEach
    void setUp() {
        manager = new ScreenManager(root -> { }, titles::add);
    }

    @Test
    void showAndBack() {
        FakeScreen menu = new FakeScreen("menu", log);
        FakeScreen profiles = new FakeScreen("profiles", log);

        manager.show(menu);
        manager.show(profiles);
        assertTrue(manager.canGoBack());

        assertTrue(manager.back());
        assertSame(menu, manager.current().orElseThrow());
        assertFalse(manager.canGoBack());
        assertFalse(manager.back());
    }

    @Test
    void callsHideBeforeShow() {
        manager.show(new FakeScreen("a", log));
        manager.show(new FakeScreen("b", log));

        assertEquals(List.of("show a", "hide a", "show b"), log);
    }

    @Test
    void resetClearsHistory() {
        manager.show(new FakeScreen("loading", log));
        manager.show(new FakeScreen("x", log));

        manager.reset(new FakeScreen("menu", log));

        assertFalse(manager.canGoBack());
    }

    @Test
    void replaceDoesNotAddHistory() {
        FakeScreen menu = new FakeScreen("menu", log);
        manager.show(menu);
        manager.show(new FakeScreen("play", log));

        manager.replace(new FakeScreen("summary", log));
        manager.back();

        assertSame(menu, manager.current().orElseThrow());
    }

    @Test
    void updatesTitle() {
        manager.show(new FakeScreen("menu", log));

        assertEquals(List.of("menu"), titles);
    }
}
