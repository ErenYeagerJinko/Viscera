package com.viscera.engine.pattern.command;

import com.viscera.engine.model.BatHost;
import com.viscera.engine.model.DiverHost;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.GhostHost;
import com.viscera.engine.model.GuardHost;
import com.viscera.engine.model.Host;
import com.viscera.engine.model.MedicHost;
import com.viscera.engine.model.MinerHost;
import com.viscera.engine.model.Parasite;
import com.viscera.engine.model.RunState;
import com.viscera.engine.model.ScoutHost;
import com.viscera.engine.pattern.strategy.BraceAbility;
import com.viscera.engine.pattern.strategy.EchoAbility;
import com.viscera.engine.pattern.strategy.FlareAbility;
import com.viscera.engine.pattern.strategy.HostAbility;
import com.viscera.engine.pattern.strategy.HydroBlastAbility;
import com.viscera.engine.pattern.strategy.MendAbility;
import com.viscera.engine.pattern.strategy.PhaseAbility;
import com.viscera.engine.pattern.strategy.SeismicSlamAbility;

import java.io.Serial;
import java.util.Objects;

/**
 * Command representing activation of a host's unique signature ability via GoF Strategy pattern.
 * Triggers ability effects and places the ability on cooldown.
 */
public class UseAbilityCommand implements Command {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String COMMAND_NAME = "ABILITY";

    private final HostAbility ability;

    public UseAbilityCommand() {
        this(null);
    }

    public UseAbilityCommand(HostAbility ability) {
        this.ability = ability;
    }

    public HostAbility getAbility() {
        return ability;
    }

    @Override
    public String getCommandName() {
        return COMMAND_NAME;
    }

    public static HostAbility resolveAbilityForHost(Host host) {
        if (host == null) {
            return null;
        }
        if (host instanceof GuardHost) {
            return new BraceAbility();
        } else if (host instanceof BatHost) {
            return new EchoAbility();
        } else if (host instanceof ScoutHost) {
            return new FlareAbility();
        } else if (host instanceof MedicHost) {
            return new MendAbility();
        } else if (host instanceof DiverHost) {
            return new HydroBlastAbility();
        } else if (host instanceof GhostHost) {
            return new PhaseAbility();
        } else if (host instanceof MinerHost) {
            return new SeismicSlamAbility();
        }

        String sig = host.getSignatureAbilityName();
        if (sig != null) {
            if ("Brace".equalsIgnoreCase(sig)) return new BraceAbility();
            if ("Echo".equalsIgnoreCase(sig)) return new EchoAbility();
            if ("Flare".equalsIgnoreCase(sig)) return new FlareAbility();
            if ("Mend".equalsIgnoreCase(sig)) return new MendAbility();
            if ("Hydro Blast".equalsIgnoreCase(sig)) return new HydroBlastAbility();
            if ("Phase".equalsIgnoreCase(sig)) return new PhaseAbility();
            if ("Seismic Slam".equalsIgnoreCase(sig)) return new SeismicSlamAbility();
        }
        return null;
    }

    @Override
    public boolean isValid(GameBoard board, Parasite parasite, RunState state) {
        if (!Command.super.isValid(board, parasite, state) || parasite.isHostless()) {
            return false;
        }
        Host host = parasite.getCurrentHost();
        if (host == null || !host.isAlive()) {
            return false;
        }
        HostAbility targetAbility = (this.ability != null) ? this.ability : resolveAbilityForHost(host);
        return targetAbility != null && targetAbility.canExecute(host);
    }

    @Override
    public boolean execute(GameBoard board, Parasite parasite, RunState state) {
        if (!isValid(board, parasite, state)) {
            return false;
        }
        Host host = parasite.getCurrentHost();
        HostAbility targetAbility = (this.ability != null) ? this.ability : resolveAbilityForHost(host);
        if (targetAbility != null) {
            targetAbility.execute(board, parasite, host);
            return true;
        }
        return false;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UseAbilityCommand that = (UseAbilityCommand) o;
        return Objects.equals(ability, that.ability);
    }

    @Override
    public int hashCode() {
        return Objects.hash(COMMAND_NAME, ability);
    }

    @Override
    public String toString() {
        return "UseAbilityCommand{ability=" + (ability != null ? ability.getAbilityName() : "AUTO_RESOLVE") + "}";
    }
}
