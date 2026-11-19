package com.viscera.engine.turn;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TurnPhaseTest {

    @Test
    @DisplayName("Should advance through canonical turn phase lifecycle")
    void testPhaseTransitions() {
        TurnPhase phase = TurnPhase.PREVIEW;

        phase = phase.next();
        assertEquals(TurnPhase.PLAYER_INPUT, phase);

        phase = phase.next();
        assertEquals(TurnPhase.PLAYER_ACTION, phase);

        phase = phase.next();
        assertEquals(TurnPhase.HAZARD_TICK, phase);

        phase = phase.next();
        assertEquals(TurnPhase.ENEMY_ACTION, phase);

        phase = phase.next();
        assertEquals(TurnPhase.POST_TURN_CHECK, phase);

        phase = phase.next();
        assertEquals(TurnPhase.PLAYER_INPUT, phase);
    }

    @Test
    @DisplayName("Should correctly classify player and simulation phases")
    void testPhaseClassification() {
        assertTrue(TurnPhase.PLAYER_INPUT.isPlayerPhase());
        assertTrue(TurnPhase.PLAYER_ACTION.isPlayerPhase());
        assertFalse(TurnPhase.ENEMY_ACTION.isPlayerPhase());

        assertTrue(TurnPhase.HAZARD_TICK.isSimulationPhase());
        assertTrue(TurnPhase.ENEMY_ACTION.isSimulationPhase());
        assertTrue(TurnPhase.POST_TURN_CHECK.isSimulationPhase());
        assertFalse(TurnPhase.PLAYER_INPUT.isSimulationPhase());
    }
}
