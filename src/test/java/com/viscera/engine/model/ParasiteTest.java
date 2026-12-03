package com.viscera.engine.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ParasiteTest {

    @Test
    @DisplayName("Parasite starts hostless with 10 HP and 8-turn window")
    void testInitialState() {
        Parasite parasite = new Parasite(new Position(3, 3));

        assertEquals(10, parasite.getCurrentHp());
        assertEquals(10, parasite.getMaxHp());
        assertTrue(parasite.isHostless());
        assertEquals(8, parasite.getHostlessTurnsRemaining());
        assertNull(parasite.getCurrentHost());
    }

    @Test
    @DisplayName("Possession binds host and incurs flat 1 HP strain cost")
    void testPossessionStrain() {
        Parasite parasite = new Parasite(new Position(0, 0));
        GuardHost host1 = new GuardHost("g1", new Position(1, 1));
        GuardHost host2 = new GuardHost("g2", new Position(2, 2));

        // First possession: flat 1 HP
        parasite.possess(host1);
        assertFalse(parasite.isHostless());
        assertEquals(host1, parasite.getCurrentHost());
        assertEquals(host1.getPosition(), parasite.getPosition());
        assertEquals(59, host1.getCurrentHp()); // 60 - 1
        assertEquals(1, parasite.getPossessionStrain());
        assertEquals(1, parasite.getSwapsThisFloor());

        // Eject
        Host ejected = parasite.eject();
        assertEquals(host1, ejected);
        assertTrue(parasite.isHostless());
        assertEquals(8, parasite.getHostlessTurnsRemaining());

        // Second possession: flat 1 HP
        parasite.possess(host2);
        assertEquals(59, host2.getCurrentHp()); // 60 - 1
        assertEquals(2, parasite.getPossessionStrain()); // 1 + 1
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
        assertEquals(7, parasite.getHostlessTurnsRemaining());

        parasite.resetHostlessTimer();
        assertEquals(8, parasite.getHostlessTurnsRemaining());
    }
}
