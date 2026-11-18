package com.viscera.engine.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GuardHostTest {

    @Test
    @DisplayName("GuardHost initializes with GDD-compliant stats")
    void testGuardStats() {
        GuardHost guard = new GuardHost(new Position(4, 5));

        assertEquals("Guard", guard.getName());
        assertEquals(GuardHost.BASE_HP, guard.getCurrentHp());
        assertEquals(30, guard.getMaxHp());
        assertEquals(1, guard.getLifeDrainPerTurn());
        assertEquals(0.70f, guard.getBeliefAccuracy(), 0.001f);
        assertEquals(6, guard.getBasicAttackDamage());
        assertEquals(1, guard.getBasicAttackRange());
        assertEquals("Brace", guard.getSignatureAbilityName());
        assertEquals(5, guard.getAbilityCooldown());
        assertEquals("Shockwave", guard.getAttackAbilityName());
        assertEquals(5, guard.getAttackAbilityCooldown());
        assertTrue(guard.getDrawbackDescription().contains("Heavy footsteps"));
    }

    @Test
    @DisplayName("GuardHost applies 1 HP drain per turn")
    void testTurnDrain() {
        GuardHost guard = new GuardHost(new Position(0, 0));
        guard.applyTurnDrain();
        assertEquals(29, guard.getCurrentHp());
    }

    @Test
    @DisplayName("GuardHost attack ability triggers cooldown")
    void testAttackAbilityCooldown() {
        GuardHost guard = new GuardHost(new Position(0, 0));
        assertTrue(guard.isAttackAbilityReady());

        guard.triggerAttackAbilityCooldown();
        assertFalse(guard.isAttackAbilityReady());
        assertEquals(5, guard.getAttackAbilityCooldownRemaining());

        guard.decrementCooldown();
        assertEquals(4, guard.getAttackAbilityCooldownRemaining());
    }
}
