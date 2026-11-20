package com.viscera.engine.pattern.state;

import com.viscera.engine.model.RunState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HostlessStateTest {

    @Test
    @DisplayName("Should track hostless turns and expire when timer reaches zero")
    void testHostlessTimer() {
        HostlessState state = new HostlessState(3);

        assertEquals("HOSTLESS", state.getStateName());
        assertEquals(3, state.getHostlessTurnsRemaining());
        assertFalse(state.isExpired());
        assertTrue(state.acceptsPlayerInput());

        state.setHostlessTurnsRemaining(1);
        assertEquals(1, state.getHostlessTurnsRemaining());
        assertFalse(state.isExpired());

        state.setHostlessTurnsRemaining(0);
        assertTrue(state.isExpired());
        assertFalse(state.acceptsPlayerInput());
    }
}
