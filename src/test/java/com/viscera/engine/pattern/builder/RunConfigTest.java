package com.viscera.engine.pattern.builder;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RunConfigTest {

    @Test
    @DisplayName("Should build standard run configuration with defaults")
    void testStandardRunConfig() {
        RunConfig config = RunConfig.standardRun(424242L);

        assertEquals(424242L, config.getSeed());
        assertEquals(RunConfig.DEFAULT_HOST_TYPE, config.getInitialHostType());
        assertEquals(RunConfig.DEFAULT_START_FLOOR, config.getStartFloor());
        assertEquals(RunConfig.DEFAULT_SCORE_MULTIPLIER, config.getScoreMultiplier());
        assertFalse(config.isGuestMode());
        assertTrue(config.isFogOfWarEnabled());
        assertTrue(config.getActiveMutators().isEmpty());
    }

    @Test
    @DisplayName("Should build guest run configuration")
    void testGuestRunConfig() {
        RunConfig config = RunConfig.guestRun();

        assertTrue(config.isGuestMode());
        assertEquals("guest", config.getPlayerId());
    }

    @Test
    @DisplayName("Should build custom run configuration with mutators and profile parameters")
    void testCustomRunConfig() {
        RunConfig config = RunConfig.builder(99999L)
                .withPlayerId("player_01")
                .withInitialHostType("MEDIC")
                .withStartFloor(3)
                .addMutator("Famine")
                .withMutators(List.of("Short Memory", "Overclocked"))
                .withScoreMultiplier(1.5f)
                .withFogOfWar(false)
                .build();

        assertEquals(99999L, config.getSeed());
        assertEquals("player_01", config.getPlayerId());
        assertEquals("MEDIC", config.getInitialHostType());
        assertEquals(3, config.getStartFloor());
        assertEquals(1.5f, config.getScoreMultiplier());
        assertFalse(config.isFogOfWarEnabled());

        assertTrue(config.hasMutator("Famine"));
        assertTrue(config.hasMutator("short memory"));
        assertTrue(config.hasMutator("Overclocked"));
        assertFalse(config.hasMutator("NonExistent"));
    }

    @Test
    @DisplayName("Should verify equals, hashCode, and toString contracts")
    void testEqualsAndHashCode() {
        RunConfig c1 = RunConfig.builder(12345L).withPlayerId("p1").addMutator("Famine").build();
        RunConfig c2 = RunConfig.builder(12345L).withPlayerId("p1").addMutator("Famine").build();
        RunConfig c3 = RunConfig.builder(54321L).withPlayerId("p2").build();

        assertEquals(c1, c2);
        assertNotEquals(c1, c3);
        assertEquals(c1.hashCode(), c2.hashCode());
        assertTrue(c1.toString().contains("RunConfig"));
    }
}
