package com.viscera.engine.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ParasiteTest {

    @Test
    @DisplayName("Parasite starts hostless with 5 HP and 5-turn window")
    void testInitialState() {
        Parasite parasite = new Parasite(new Position(3, 3));

        assertEquals(5, parasite.getCurrentHp());
        assertEquals(5, parasite.getMaxHp());
        assertTrue(parasite.isHostless());
        assertEquals(5, parasite.getHostlessTurnsRemaining());
        assertNull(parasite.getCurrentHost());
    }

    @Test
    @DisplayName("Possession binds host and incurs progressive strain cost")
    void testPossessionStrain() {
        Parasite parasite = new Parasite(new Position(0, 0));
        GuardHost host1 = new GuardHost("g1", new Position(1, 1));
        GuardHost host2 = new GuardHost("g2", new Position(2, 2));

        // First possession: cost = 1 + 0 = 1 HP
        parasite.possess(host1);
        assertFalse(parasite.isHostless());
        assertEquals(host1, parasite.getCurrentHost());
        assertEquals(host1.getPosition(), parasite.getPosition());
        assertEquals(29, host1.getCurrentHp()); // 30 - 1
        assertEquals(1, parasite.getPossessionStrain());
        assertEquals(1, parasite.getSwapsThisFloor());

        // Eject
        Host ejected = parasite.eject();
        assertEquals(host1, ejected);
        assertTrue(parasite.isHostless());
        assertEquals(5, parasite.getHostlessTurnsRemaining());

        // Second possession: cost = 1 + 1 = 2 HP
        parasite.possess(host2);
        assertEquals(28, host2.getCurrentHp()); // 30 - 2
        assertEquals(3, parasite.getPossessionStrain()); // 1 + 2
        assertEquals(2, parasite.getSwapsThisFloor());

        // Next floor resets floor swaps
        parasite.nextFloor();
        assertEquals(0, parasite.getSwapsThisFloor());
        assertEquals(2, parasite.getTotalSwaps());
    }

    @Test
    @DisplayName("Hostless timer decrements correctly")
    void testHostlessCountdown() {
        Parasite parasite = new Parasite(new Position(0, 0));

        parasite.decrementHostlessTurns();
        assertEquals(4, parasite.getHostlessTurnsRemaining());

        parasite.resetHostlessTimer();
        assertEquals(5, parasite.getHostlessTurnsRemaining());
    }
}
