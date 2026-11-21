package com.viscera.engine.pattern.command;

import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Host;
import com.viscera.engine.model.Parasite;
import com.viscera.engine.model.RunState;

import java.io.Serial;
import java.util.Objects;

/**
 * Command representing skipping or waiting a player turn while remaining stationary.
 * Advances simulation turn counters and applies host life drain or hostless grace timers.
 */
public class SkipCommand implements Command {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String COMMAND_NAME = "SKIP";

    public SkipCommand() {
    }

    @Override
    public String getCommandName() {
        return COMMAND_NAME;
    }

    @Override
    public boolean isValid(GameBoard board, Parasite parasite, RunState state) {
        return Command.super.isValid(board, parasite, state);
    }

    @Override
    public boolean execute(GameBoard board, Parasite parasite, RunState state) {
        if (!isValid(board, parasite, state)) {
            return false;
        }

        // Host life drain or hostless counter decrement
        Host host = parasite.getCurrentHost();
        if (host != null && host.isAlive()) {
            host.applyTurnDrain();
            host.decrementCooldown();
            if (!host.isAlive()) {
                parasite.eject();
            }
        } else if (parasite.isHostless()) {
            parasite.decrementHostlessTurns();
            if (parasite.getHostlessTurnsRemaining() <= 0) {
                parasite.takeDamage(parasite.getCurrentHp());
            }
        }

        if (state != null) {
            state.incrementTurn();
        }

        return true;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        return o != null && getClass() == o.getClass();
    }

    @Override
    public int hashCode() {
        return Objects.hash(COMMAND_NAME);
    }

    @Override
    public String toString() {
        return "SkipCommand{}";
    }
}
