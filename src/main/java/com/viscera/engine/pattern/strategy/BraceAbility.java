package com.viscera.engine.pattern.strategy;

import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.GuardHost;
import com.viscera.engine.model.Host;
import com.viscera.engine.model.Parasite;

import java.io.Serial;

/**
 * Strategy implementation of the GuardHost signature ability: Brace.
 * Hardens exoskeleton and defensive posture, granting 50% damage reduction
 * for 2 consecutive turns.
 */
public class BraceAbility implements HostAbility {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String ABILITY_NAME = "Brace";
    public static final int COOLDOWN_TURNS = 5;
    public static final int BUFF_DURATION_TURNS = 2;
    public static final float DAMAGE_REDUCTION_FACTOR = 0.50f;

    private int activeTurnsRemaining;

    public BraceAbility() {
        this.activeTurnsRemaining = 0;
    }

    @Override
    public void execute(GameBoard board, Parasite parasite, Host host) {
        if (!canExecute(host)) {
            return;
        }

        this.activeTurnsRemaining = BUFF_DURATION_TURNS;
        // the buff lives on the host: this ability object is made fresh for each use
        host.brace(BUFF_DURATION_TURNS);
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

    public boolean isActive() {
        return activeTurnsRemaining > 0;
    }

    public int getActiveTurnsRemaining() {
        return activeTurnsRemaining;
    }

    public void onTurnTick() {
        if (activeTurnsRemaining > 0) {
            activeTurnsRemaining--;
        }
    }

    /**
     * Applies the 50% damage reduction modifier if Brace is currently active.
     *
     * @param incomingDamage raw unmitigated damage
     * @return mitigated damage value
     */
    public int mitigateDamage(int incomingDamage) {
        if (!isActive() || incomingDamage <= 0) {
            return incomingDamage;
        }
        return Math.max(1, (int) Math.ceil(incomingDamage * DAMAGE_REDUCTION_FACTOR));
    }
}
