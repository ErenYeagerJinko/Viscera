package com.viscera.engine.pattern.command;

import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Host;
import com.viscera.engine.model.Parasite;
import com.viscera.engine.model.RunState;

import java.io.Serial;
import java.util.Objects;

/**
 * Command that ejects the parasite organism from its current host into a hostless state.
 * Resets the parasite's hostless grace timer and frees the host.
 */
public class EjectCommand implements Command {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String COMMAND_NAME = "EJECT";

    private final boolean enforceLieThreshold;

    public EjectCommand() {
        this(false);
    }

    public EjectCommand(boolean enforceLieThreshold) {
        this.enforceLieThreshold = enforceLieThreshold;
    }

    public boolean isEnforceLieThreshold() {
        return enforceLieThreshold;
    }

    @Override
    public String getCommandName() {
        return COMMAND_NAME;
    }

    @Override
    public boolean isValid(GameBoard board, Parasite parasite, RunState state) {
        if (!Command.super.isValid(board, parasite, state)) {
            return false;
        }
        if (parasite.isHostless() || parasite.getCurrentHost() == null) {
            return false;
        }
        Host host = parasite.getCurrentHost();
        if (enforceLieThreshold) {
            return host.isEjectUnlocked() || !host.isAlive();
        }
        return true;
    }

    @Override
    public boolean execute(GameBoard board, Parasite parasite, RunState state) {
        if (!isValid(board, parasite, state)) {
            return false;
        }
        Host host = parasite.getCurrentHost();
        if (host != null) {
            parasite.eject();
            return true;
        }
        return false;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        EjectCommand that = (EjectCommand) o;
        return enforceLieThreshold == that.enforceLieThreshold;
    }

    @Override
    public int hashCode() {
        return Objects.hash(COMMAND_NAME, enforceLieThreshold);
    }

    @Override
    public String toString() {
        return "EjectCommand{enforceLieThreshold=" + enforceLieThreshold + "}";
    }
}
