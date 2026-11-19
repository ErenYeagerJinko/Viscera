package com.viscera.engine.pattern.strategy;

import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Host;
import com.viscera.engine.model.Parasite;

import java.io.Serializable;

/**
 * Strategy pattern interface for modular host active abilities.
 * Encapsulates unique abilities (Brace, Echo, Flare, Mend) and executes
 * effects on the board, parasite, or host while triggering cooldowns.
 */
public interface HostAbility extends Serializable {

    /**
     * Executes the unique host ability.
     *
     * @param board    active game board
     * @param parasite controlling parasite
     * @param host     possessed host activating ability
     */
    void execute(GameBoard board, Parasite parasite, Host host);

    /**
     * Returns the human-readable display name of the ability.
     *
     * @return ability name string
     */
    String getAbilityName();

    /**
     * Returns the base cooldown period in turns.
     *
     * @return turns required to recharge
     */
    int getCooldownTurns();

    /**
     * Verifies whether the host is currently in a state to activate the ability.
     *
     * @param host activating host
     * @return true if ready and not on cooldown
     */
    default boolean canExecute(Host host) {
        return host != null && host.isAlive() && host.isAbilityReady();
    }
}
