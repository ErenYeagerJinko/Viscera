package com.viscera.engine.pattern.strategy;

import com.viscera.engine.model.MedicHost;
import com.viscera.engine.model.Position;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MendAbilityTest {

    @Test
    @DisplayName("Should restore 5 HP to host and enforce 6-turn cooldown")
    void testExecuteMend() {
        MendAbility mend = new MendAbility();
        MedicHost host = new MedicHost(new Position(0, 0));

        assertEquals("Mend", mend.getAbilityName());
        assertEquals(6, mend.getCooldownTurns());
        assertEquals(10, mend.getHealAmount());

        // Wound host from 40 HP down to 30 HP
        host.takeDamage(10);
        assertEquals(30, host.getCurrentHp());

        mend.execute(null, null, host);

        assertEquals(40, host.getCurrentHp()); // 30 + 10
        assertFalse(host.isAbilityReady());   // On cooldown
    }

    @Test
    @DisplayName("Should cap healing at host maximum HP")
    void testHealCappedAtMaxHp() {
        MendAbility mend = new MendAbility();
        MedicHost host = new MedicHost(new Position(0, 0)); // Max HP = 40

        host.takeDamage(2); // 38 HP
        mend.execute(null, null, host);

        assertEquals(40, host.getCurrentHp());
    }
}
