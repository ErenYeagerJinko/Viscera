package com.viscera.engine.pattern.strategy;

import com.viscera.engine.model.GuardHost;
import com.viscera.engine.model.Position;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BraceAbilityTest {

    @Test
    @DisplayName("Should activate 2-turn damage mitigation and trigger host cooldown")
    void testExecuteBrace() {
        BraceAbility brace = new BraceAbility();
        GuardHost host = new GuardHost(new Position(1, 1));

        assertFalse(brace.isActive());
        assertTrue(brace.canExecute(host));

        brace.execute(null, null, host);

        assertTrue(brace.isActive());
        assertEquals(2, brace.getActiveTurnsRemaining());
        assertFalse(host.isAbilityReady()); // 5 turns cooldown triggered

        // 50% damage reduction check (10 dmg -> 5 dmg)
        assertEquals(5, brace.mitigateDamage(10));
        assertEquals(3, brace.mitigateDamage(5)); // ceil(2.5) -> 3
    }

    @Test
    @DisplayName("Should decrement duration on tick and expire after 2 turns")
    void testDurationTick() {
        BraceAbility brace = new BraceAbility();
        GuardHost host = new GuardHost(new Position(1, 1));

        brace.execute(null, null, host);

        brace.onTurnTick();
        assertEquals(1, brace.getActiveTurnsRemaining());
        assertTrue(brace.isActive());

        brace.onTurnTick();
        assertEquals(0, brace.getActiveTurnsRemaining());
        assertFalse(brace.isActive());

        // When inactive, does not mitigate damage
        assertEquals(10, brace.mitigateDamage(10));
    }
}
