package com.viscera.engine.pattern.state;

import com.viscera.engine.model.Parasite;
import com.viscera.engine.model.RunState;
import com.viscera.engine.turn.TurnEngine;

import java.io.Serial;

/**
 * Concrete state active when the Parasite is ejected and operating without a host organism.
 * Enforces high-stakes vulnerability:
 * - 5-turn maximum grace period countdown.
 * - Restricts actions exclusively to movement and host possession (host abilities disabled).
 * - Expiration of grace turns without possessing a host triggers GameOverState.
 */
public class HostlessState implements GameState {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String STATE_NAME = "HOSTLESS";

    private int hostlessTurnsRemaining;
    private boolean expired;

    public HostlessState() {
        this(Parasite.DEFAULT_HOSTLESS_TURNS);
    }

    public HostlessState(int initialTurns) {
        this.hostlessTurnsRemaining = Math.max(1, initialTurns);
        this.expired = false;
    }

    @Override
    public void enter(RunState state) {
        this.expired = false;
    }

    @Override
    public void update(RunState state, TurnEngine engine) {
        if (engine != null) {
            Parasite parasite = engine.getActiveParasite();
            if (parasite != null) {
                this.hostlessTurnsRemaining = parasite.getHostlessTurnsRemaining();
                if (parasite.getHostlessTurnsRemaining() <= 0) {
                    this.expired = true;
                }
            }
        }
    }

    @Override
    public void exit(RunState state) {
        // Exiting hostless state means player has either possessed a host or perished
    }

    public int getHostlessTurnsRemaining() {
        return hostlessTurnsRemaining;
    }

    public void setHostlessTurnsRemaining(int turns) {
        this.hostlessTurnsRemaining = Math.max(0, turns);
        if (this.hostlessTurnsRemaining == 0) {
            this.expired = true;
        }
    }

    public boolean isExpired() {
        return expired;
    }

    @Override
    public String getStateName() {
        return STATE_NAME;
    }

    @Override
    public boolean acceptsPlayerInput() {
        // Accepts movement and possession inputs only; abilities are disabled
        return !expired;
    }
}
