package com.viscera.engine.pattern.command;

import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Parasite;
import com.viscera.engine.model.RunState;

import java.io.Serializable;

/**
 * Command pattern interface encapsulating discrete player turn actions.
 * Guarantees decoupling between user intent and turn execution, while enabling
 * exact chronological logging and run replayability via CommandHistory.
 */
public interface Command extends Serializable {

    /**
     * Executes the encapsulated turn command against the active game state.
     *
     * @param board    active game board containing terrain, hazards, and entities
     * @param parasite the player's controlling parasite organism
     * @param state    authoritative run state counters and trust meter
     * @return true if command executed successfully, false if command failed or was invalid
     */
    boolean execute(GameBoard board, Parasite parasite, RunState state);

    /**
     * Returns the identifying name of the command.
     *
     * @return command name string
     */
    String getCommandName();

    /**
     * Validates whether this command can be legally executed in the current game context.
     *
     * @param board    active game board
     * @param parasite controlling parasite
     * @param state    active run state
     * @return true if execution preconditions are met
     */
    default boolean isValid(GameBoard board, Parasite parasite, RunState state) {
        return board != null && parasite != null && parasite.isAlive() && state != null && state.isActive();
    }
}
