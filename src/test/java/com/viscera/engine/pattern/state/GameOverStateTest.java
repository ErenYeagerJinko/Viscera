package com.viscera.engine.pattern.state;

import com.viscera.engine.model.RunState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GameOverStateTest {

    @Test
    @DisplayName("Should de-activate run state, block inputs, and package run summary")
    void testGameOverLifecycle() {
        GameOverState state = new GameOverState("Crushed by Warden", false);
        RunState runState = new RunState(500L);
        runState.addScore(1250);

        assertTrue(runState.isActive());
        assertEquals("GAME_OVER", state.getStateName());
        assertFalse(state.acceptsPlayerInput());

        state.enter(runState);

        assertFalse(runState.isActive()); // Run marked inactive
        assertEquals(1250, state.getFinalScore());
        assertEquals("Crushed by Warden", state.getCauseOfDeath());
        assertFalse(state.isVictory());
        assertTrue(state.isRunSummaryReady());
    }

    @Test
    @DisplayName("Should handle campaign victory state")
    void testVictoryState() {
        GameOverState state = new GameOverState("The Warden was defeated!", true);
        assertTrue(state.isVictory());
        assertEquals("The Warden was defeated!", state.getCauseOfDeath());
    }
}
