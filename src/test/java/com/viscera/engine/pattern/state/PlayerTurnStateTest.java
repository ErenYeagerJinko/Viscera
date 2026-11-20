package com.viscera.engine.pattern.state;

import com.viscera.engine.model.RunState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PlayerTurnStateTest {

    @Test
    @DisplayName("Should accept player inputs until action is executed")
    void testInputAcceptance() {
        PlayerTurnState state = new PlayerTurnState();
        RunState runState = new RunState(10L);

        assertEquals("PLAYER_TURN", state.getStateName());

        state.enter(runState);
        assertTrue(state.acceptsPlayerInput());
        assertFalse(state.hasActionExecuted());

        state.setActionExecuted(true);
        assertFalse(state.acceptsPlayerInput());
        assertTrue(state.hasActionExecuted());

        // Reset on re-entering state
        state.enter(runState);
        assertTrue(state.acceptsPlayerInput());
    }
}
