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
        assertEquals(5, mend.getHealAmount());

        // Wound host from 20 HP down to 10 HP
        host.takeDamage(10);
        assertEquals(10, host.getCurrentHp());

        mend.execute(null, null, host);

        assertEquals(15, host.getCurrentHp()); // 10 + 5
        assertFalse(host.isAbilityReady());   // On cooldown
    }

    @Test
    @DisplayName("Should cap healing at host maximum HP")
    void testHealCappedAtMaxHp() {
        MendAbility mend = new MendAbility();
        MedicHost host = new MedicHost(new Position(0, 0)); // Max HP = 20

        host.takeDamage(2); // 18 HP
        mend.execute(null, null, host);

        assertEquals(20, host.getCurrentHp());
    }
}
