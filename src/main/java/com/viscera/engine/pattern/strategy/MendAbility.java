package com.viscera.engine.pattern.strategy;

import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Host;
import com.viscera.engine.model.MedicHost;
import com.viscera.engine.model.Parasite;

import java.io.Serial;

/**
 * Strategy implementation of the MedicHost signature ability: Mend.
 * Stimulates cellular bio-regeneration, restoring 5 HP to the active host.
 * Bound by a 6-turn cooldown according to GDD §3 specifications.
 */
public class MendAbility implements HostAbility {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String ABILITY_NAME = "Mend";
    public static final int COOLDOWN_TURNS = 6;
    public static final int HEAL_AMOUNT = 10;

    public MendAbility() {
    }

    @Override
    public void execute(GameBoard board, Parasite parasite, Host host) {
        if (!canExecute(host)) {
            return;
        }

        host.heal(HEAL_AMOUNT);
        host.triggerCooldown();
    }

    @Override
    public String getAbilityName() {
        return ABILITY_NAME;
    }

    @Override
    public int getCooldownTurns() {
        return COOLDOWN_TURNS;
    }

    public int getHealAmount() {
        return HEAL_AMOUNT;
    }
}
