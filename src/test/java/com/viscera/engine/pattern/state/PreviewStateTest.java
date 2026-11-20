package com.viscera.engine.pattern.state;

import com.viscera.engine.model.RunState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PreviewStateTest {

    @Test
    @DisplayName("Should initialize PreviewState with duration and block player input")
    void testInitialization() {
        PreviewState state = new PreviewState(4.0f);

        assertEquals("PREVIEW", state.getStateName());
        assertEquals(4.0f, state.getDurationSeconds());
        assertEquals(4.0f, state.getTimeRemainingSeconds());
        assertFalse(state.isExpired());
        assertFalse(state.acceptsPlayerInput());
    }

    @Test
    @DisplayName("Should tick down duration and expire when time runs out")
    void testTickAndExpiration() {
        PreviewState state = new PreviewState(3.0f);
        RunState runState = new RunState(1L);
        state.enter(runState);

        state.tick(1.5f);
        assertEquals(1.5f, state.getTimeRemainingSeconds());
        assertFalse(state.isExpired());

        state.tick(1.5f);
        assertEquals(0.0f, state.getTimeRemainingSeconds());
        assertTrue(state.isExpired());
    }
}
