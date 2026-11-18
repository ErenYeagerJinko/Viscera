package com.viscera.engine.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BatHostTest {

    @Test
    @DisplayName("BatHost initializes with GDD-compliant stats")
    void testBatStats() {
        BatHost bat = new BatHost(new Position(2, 3));

        assertEquals("Bat", bat.getName());
        assertEquals(BatHost.BASE_HP, bat.getCurrentHp());
        assertEquals(18, bat.getMaxHp());
        assertEquals(2, bat.getLifeDrainPerTurn());
        assertEquals(0.80f, bat.getBeliefAccuracy(), 0.001f);
        assertEquals(4, bat.getBasicAttackDamage());
        assertEquals(1, bat.getBasicAttackRange());
        assertEquals("Echo", bat.getSignatureAbilityName());
        assertEquals(5, bat.getAbilityCooldown());
        assertNull(bat.getAttackAbilityName());
        assertTrue(bat.getDrawbackDescription().contains("Light sensitivity"));
    }

    @Test
    @DisplayName("BatHost applies 2 HP drain per turn")
    void testTurnDrain() {
        BatHost bat = new BatHost(new Position(0, 0));
        bat.applyTurnDrain();
        assertEquals(16, bat.getCurrentHp());
    }

    @Test
    @DisplayName("BatHost takes doubled damage from hazards")
    void testHazardDamageDoubling() {
        BatHost bat = new BatHost(new Position(0, 0));
        bat.takeHazardDamage(5); // 5 base hazard damage -> 10 damage
        assertEquals(8, bat.getCurrentHp());
    }
}
