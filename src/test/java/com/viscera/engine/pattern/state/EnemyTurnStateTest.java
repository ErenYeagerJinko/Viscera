package com.viscera.engine.pattern.state;

import com.viscera.engine.model.RunState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EnemyTurnStateTest {

    @Test
    @DisplayName("Should suppress player inputs and advance turn complete flag")
    void testEnemyTurnLifecycle() {
        EnemyTurnState state = new EnemyTurnState();
        RunState runState = new RunState(20L);

        assertEquals("ENEMY_TURN", state.getStateName());
        assertFalse(state.acceptsPlayerInput());

        state.enter(runState);
        assertFalse(state.isTurnComplete());

        state.update(runState, null);
        assertTrue(state.isTurnComplete());

        state.exit(runState);
        assertFalse(state.isTurnComplete());
    }
}
