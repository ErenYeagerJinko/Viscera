package com.viscera.engine.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ScoutHostTest {

    @Test
    @DisplayName("ScoutHost initializes with GDD-compliant stats")
    void testScoutStats() {
        ScoutHost scout = new ScoutHost(new Position(1, 2));

        assertEquals("Scout", scout.getName());
        assertEquals(ScoutHost.BASE_HP, scout.getCurrentHp());
        assertEquals(15, scout.getMaxHp());
        assertEquals(1, scout.getLifeDrainPerTurn());
        assertEquals(0.90f, scout.getBeliefAccuracy(), 0.001f);
        assertEquals(4, scout.getBasicAttackDamage());
        assertEquals(3, scout.getBasicAttackRange());
        assertEquals("Flare", scout.getSignatureAbilityName());
        assertEquals(3, scout.getAbilityCooldown());
        assertEquals("Piercing Shot", scout.getAttackAbilityName());
        assertEquals(5, scout.getAttackAbilityCooldown());
        assertTrue(scout.getDrawbackDescription().contains("Fragile frame"));
    }

    @Test
    @DisplayName("ScoutHost applies 1 HP drain per turn")
    void testTurnDrain() {
        ScoutHost scout = new ScoutHost(new Position(0, 0));
        scout.applyTurnDrain();
        assertEquals(14, scout.getCurrentHp());
    }
}
