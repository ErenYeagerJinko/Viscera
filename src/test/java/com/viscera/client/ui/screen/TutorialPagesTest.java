package com.viscera.client.ui.screen;

import com.viscera.client.ui.input.GameAction;
import com.viscera.client.ui.input.KeyBindingConfig;
import javafx.scene.input.KeyCode;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TutorialPagesTest {

    private static String allText(List<TutorialPages.Page> pages) {
        StringBuilder text = new StringBuilder();
        pages.forEach(p -> text.append(p.title()).append('\n').append(p.body()).append('\n'));
        return text.toString();
    }

    @Test
    void everyPageHasTitleAndText() {
        for (TutorialPages.Page page : TutorialPages.pages(KeyBindingConfig.defaults())) {
            assertFalse(page.title().isBlank());
            assertFalse(page.body().isBlank());
        }
    }

    @Test
    void mentionsTheGddNumbers() {
        String text = allText(TutorialPages.pages(KeyBindingConfig.defaults()));

        assertTrue(text.contains("5 seconds"), "preview length");
        assertTrue(text.contains("2 recalls"), "recalls per floor");
        assertTrue(text.contains("10 trust"), "trust lost per lie");
        assertTrue(text.contains("2 lies"), "lies needed to eject");
        assertTrue(text.contains("5 turns"), "hostless window");
        assertTrue(text.contains("500 points"), "floor score");
    }

    @Test
    void controlsPageUsesTheCurrentBindings() {
        KeyBindingConfig keys = KeyBindingConfig.defaults();
        keys.rebind(GameAction.ATTACK, 0, KeyCode.J);

        String text = allText(TutorialPages.pages(keys));

        assertTrue(text.contains("Attack: J"));
    }
}
