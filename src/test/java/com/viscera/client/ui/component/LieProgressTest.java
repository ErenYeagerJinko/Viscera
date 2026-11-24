package com.viscera.client.ui.component;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LieProgressTest {

    @Test
    void countsUpToTheGoalThenSaysEjectIsReady() {
        assertEquals("lies 0/2", GameHud.lieProgress(0, 2));
        assertEquals("lies 1/2", GameHud.lieProgress(1, 2));
        assertEquals("eject ready", GameHud.lieProgress(2, 2));
        assertEquals("eject ready", GameHud.lieProgress(4, 2), "never 'lies 4/2'");
    }
}
