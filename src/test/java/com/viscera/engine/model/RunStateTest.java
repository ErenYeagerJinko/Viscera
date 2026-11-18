package com.viscera.engine.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RunStateTest {

    @Test
    @DisplayName("RunState initializes default metrics according to GDD")
    void testInitialMetrics() {
        RunState state = new RunState(123456789L);

        assertEquals(123456789L, state.getSeed());
        assertEquals(1, state.getCurrentFloorIndex());
        assertEquals(0, state.getCurrentSectionIndex());
        assertEquals(0, state.getTurnCount());
        assertEquals(0, state.getFloorTurnCount());
        assertEquals(100, state.getTrustScore());
        assertEquals(0, state.getTotalLiesCaught());
        assertEquals(2, state.getRecallsRemaining());
        assertEquals(0, state.getTotalScore());
        assertTrue(state.isActive());
        assertFalse(state.isVictory());
        assertFalse(state.isGameOver());
    }

    @Test
    @DisplayName("Trust score clamps within [0, 100]")
    void testTrustClamping() {
        RunState state = new RunState(42L);

        state.adjustTrust(-30);
        assertEquals(70, state.getTrustScore());

        state.adjustTrust(50);
        assertEquals(100, state.getTrustScore());

        state.adjustTrust(-150);
        assertEquals(0, state.getTrustScore());
    }

    @Test
    @DisplayName("Floor progression resets floor turns, lies, and recalls")
    void testNextFloor() {
        RunState state = new RunState(42L);

        state.incrementTurn();
        state.incrementLiesCaught();
        state.useRecall();

        assertEquals(1, state.getFloorTurnCount());
        assertEquals(1, state.getFloorLiesCaught());
        assertEquals(1, state.getRecallsRemaining());

        state.nextFloor();

        assertEquals(2, state.getCurrentFloorIndex());
        assertEquals(0, state.getFloorTurnCount());
        assertEquals(0, state.getFloorLiesCaught());
        assertEquals(2, state.getRecallsRemaining());
        assertEquals(1, state.getTurnCount());
        assertEquals(1, state.getTotalLiesCaught());
    }

    @Test
    @DisplayName("Recalls can be consumed up to floor allowance")
    void testRecalls() {
        RunState state = new RunState(42L);

        assertTrue(state.useRecall());
        assertEquals(1, state.getRecallsRemaining());
        assertTrue(state.useRecall());
        assertEquals(0, state.getRecallsRemaining());
        assertFalse(state.useRecall());
    }

    @Test
    @DisplayName("State termination flags update active lifecycle")
    void testLifecycleFlags() {
        RunState state = new RunState(42L);

        state.setGameOver(true);
        assertTrue(state.isGameOver());
        assertFalse(state.isActive());

        RunState winState = new RunState(42L);
        winState.setVictory(true);
        assertTrue(winState.isVictory());
        assertFalse(winState.isActive());
    }
}
