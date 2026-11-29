package com.viscera.engine.pattern.strategy;

import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.GhostHost;
import com.viscera.engine.model.Host;
import com.viscera.engine.model.Parasite;

import java.io.Serial;

/**
 * GhostHost signature ability: Phase.
 * Grants 3 phase charges allowing the host to phase through 3 walls,
 * phase through 3 hazards, or evade 3 enemy attacks.
 */
public class PhaseAbility implements HostAbility {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String ABILITY_NAME = "Phase";
    public static final int COOLDOWN_TURNS = 4;
    public static final int CHARGES = GhostHost.PHASE_CHARGES;

    @Override
    public void execute(GameBoard board, Parasite parasite, Host host) {
        if (!canExecute(host)) {
            return;
        }
        host.setPhaseCharges(CHARGES);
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
}
