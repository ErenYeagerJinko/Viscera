package com.viscera.engine.turn;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TurnResultTest {

    @Test
    @DisplayName("Should initialize TurnResult and accurately expose attributes")
    void testConstructorAndGetters() {
        TurnResult result = new TurnResult(true, 5, true, false, false, "Landed on spikes");

        assertTrue(result.isTurnSuccessful());
        assertEquals(5, result.getDamageDealtToPlayer());
        assertTrue(result.isLieCaught());
        assertFalse(result.isFloorCompleted());
        assertFalse(result.isGameOver());
        assertEquals("Landed on spikes", result.getMessage());
        assertEquals(TurnPhase.POST_TURN_CHECK, result.getCurrentPhase());
    }

    @Test
    @DisplayName("Should create correct preset results via factory methods")
    void testFactoryMethods() {
        TurnResult success = TurnResult.success("Moved successfully");
        assertTrue(success.isTurnSuccessful());
        assertFalse(success.isGameOver());

        TurnResult failure = TurnResult.failure("Blocked by wall");
        assertFalse(failure.isTurnSuccessful());
        assertEquals(TurnPhase.PLAYER_INPUT, failure.getCurrentPhase());

        TurnResult floorClear = TurnResult.floorComplete("Reached exit");
        assertTrue(floorClear.isFloorCompleted());

        TurnResult gameOver = TurnResult.gameOver("Died");
        assertTrue(gameOver.isGameOver());
    }

    @Test
    @DisplayName("Should verify value equality based on fields")
    void testEquality() {
        TurnResult r1 = new TurnResult(true, 0, false, false, false, "ok", TurnPhase.POST_TURN_CHECK);
        TurnResult r2 = new TurnResult(true, 0, false, false, false, "ok", TurnPhase.POST_TURN_CHECK);
        TurnResult r3 = new TurnResult(false, 0, false, false, false, "fail", TurnPhase.PLAYER_INPUT);

        assertEquals(r1, r2);
        assertNotEquals(r1, r3);
        assertEquals(r1.hashCode(), r2.hashCode());
    }
}
