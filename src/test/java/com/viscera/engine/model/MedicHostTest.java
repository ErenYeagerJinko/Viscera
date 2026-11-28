package com.viscera.engine.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MedicHostTest {

    @Test
    @DisplayName("MedicHost initializes with GDD-compliant stats")
    void testMedicStats() {
        MedicHost medic = new MedicHost(new Position(3, 4));

        assertEquals("Medic", medic.getName());
        assertEquals(MedicHost.BASE_HP, medic.getCurrentHp());
        assertEquals(40, medic.getMaxHp());
        assertEquals(2, medic.getLifeDrainPerTurn());
        assertEquals(0.75f, medic.getBeliefAccuracy(), 0.001f);
        assertEquals(2, medic.getBasicAttackDamage());
        assertEquals(1, medic.getBasicAttackRange());
        assertEquals("Mend", medic.getSignatureAbilityName());
        assertEquals(6, medic.getAbilityCooldown());
        assertNull(medic.getAttackAbilityName());
        assertTrue(medic.getDrawbackDescription().contains("Sluggish pace"));
    }

    @Test
    @DisplayName("MedicHost applies 2 HP drain per turn")
    void testTurnDrain() {
        MedicHost medic = new MedicHost(new Position(0, 0));
        medic.applyTurnDrain();
        assertEquals(38, medic.getCurrentHp());
    }

    @Test
    @DisplayName("MedicHost mend heals 5 HP capped at max")
    void testMendHealing() {
        MedicHost medic = new MedicHost(new Position(0, 0));
        medic.takeDamage(10);
        assertEquals(30, medic.getCurrentHp());

        medic.mend();
        assertEquals(35, medic.getCurrentHp());

        medic.mend();
        assertEquals(40, medic.getCurrentHp());
    }
}
