package com.viscera.engine.pattern.strategy;

import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.GuardHost;
import com.viscera.engine.model.Host;
import com.viscera.engine.model.Parasite;
import com.viscera.engine.model.Position;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HostAbilityTest {

    private static class DummyAbility implements HostAbility {
        private boolean executed = false;

        @Override
        public void execute(GameBoard board, Parasite parasite, Host host) {
            this.executed = true;
            host.triggerCooldown();
        }

        @Override
        public String getAbilityName() {
            return "Dummy Shield";
        }

        @Override
        public int getCooldownTurns() {
            return 3;
        }
    }

    @Test
    @DisplayName("Should validate ability execution readiness based on host cooldown")
    void testCanExecute() {
        DummyAbility ability = new DummyAbility();
        GuardHost host = new GuardHost(new Position(0, 0));

        assertTrue(ability.canExecute(host));

        ability.execute(null, null, host);
        assertTrue(ability.executed);
        assertFalse(ability.canExecute(host)); // On cooldown!

        // Decrement cooldown until ready
        while (!host.isAbilityReady()) {
            host.decrementCooldown();
        }
        assertTrue(ability.canExecute(host));
    }
}
