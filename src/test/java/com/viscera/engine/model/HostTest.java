package com.viscera.engine.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HostTest {

    static class DummyHost extends Host {
        public DummyHost(Position pos) {
            super("dummy", "DummyHost", pos, 25, 1, 4, 0.80f, 5, 1, "DummyAbility", "None");
        }

        @Override
        public void applyTurnDrain() {
            takeDamage(lifeDrainPerTurn);
        }
    }

    @Test
    @DisplayName("Host eject unlocks after reaching 2 caught lies")
    void testEjectUnlockThreshold() {
        DummyHost host = new DummyHost(new Position(1, 1));

        assertFalse(host.isEjectUnlocked());
        assertEquals(0, host.getCaughtLiesCount());

        host.incrementCaughtLies();
        assertFalse(host.isEjectUnlocked());
        assertEquals(1, host.getCaughtLiesCount());

        host.incrementCaughtLies();
        assertTrue(host.isEjectUnlocked());
        assertEquals(2, host.getCaughtLiesCount());

        host.resetCaughtLies();
        assertFalse(host.isEjectUnlocked());
    }

    @Test
    @DisplayName("Ability cooldown triggers and decrements in turns")
    void testAbilityCooldownCycle() {
        DummyHost host = new DummyHost(new Position(1, 1));

        assertTrue(host.isAbilityReady());
        assertEquals(0, host.getCooldownRemaining());

        host.triggerCooldown();
        assertFalse(host.isAbilityReady());
        assertEquals(4, host.getCooldownRemaining());

        host.decrementCooldown();
        assertEquals(3, host.getCooldownRemaining());

        host.decrementCooldown();
        host.decrementCooldown();
        host.decrementCooldown();
        assertEquals(0, host.getCooldownRemaining());
        assertTrue(host.isAbilityReady());
    }

    @Test
    @DisplayName("Turn drain deducts host vitality")
    void testTurnDrain() {
        DummyHost host = new DummyHost(new Position(1, 1));
        assertEquals(25, host.getCurrentHp());

        host.applyTurnDrain();
        assertEquals(24, host.getCurrentHp());
    }
}
