package com.viscera.engine.pattern.state;

import com.viscera.engine.model.Relic;
import com.viscera.engine.model.RelicType;
import com.viscera.engine.model.RunState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FloorCompleteStateTest {

    @Test
    @DisplayName("Should award score and handle relic selection before floor transition")
    void testFloorCompletionWorkflow() {
        FloorCompleteState state = new FloorCompleteState();
        RunState runState = new RunState(100L);

        assertEquals("FLOOR_COMPLETE", state.getStateName());
        assertFalse(state.acceptsPlayerInput());
        assertEquals(1, runState.getCurrentFloorIndex());

        state.setAwardedScore(650);
        state.enter(runState);
        assertEquals(650, runState.getTotalScore());

        // Offer 3 relics
        Relic r1 = new Relic(RelicType.IRON_PLATING);
        Relic r2 = new Relic(RelicType.SENSORY_WEB);
        Relic r3 = new Relic(RelicType.CHRONO_ANCHOR);
        state.setOfferedRelics(List.of(r1, r2, r3));

        assertEquals(3, state.getOfferedRelics().size());
        assertFalse(state.isReadyForNextFloor());

        // Select a relic
        state.selectRelic(r2);
        assertEquals(r2, state.getChosenRelic());
        assertTrue(state.isReadyForNextFloor());

        // Exit transitions floor counter
        state.exit(runState);
        assertEquals(2, runState.getCurrentFloorIndex());
    }
}
