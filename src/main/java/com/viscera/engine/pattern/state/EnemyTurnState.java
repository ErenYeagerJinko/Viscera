package com.viscera.engine.pattern.state;

import com.viscera.engine.model.RunState;
import com.viscera.engine.turn.TurnEngine;

import java.io.Serial;

/**
 * Concrete state representing the autonomous enemy decision and action phase.
 * Advances enemy sensory detection, moves, attack executions, and telegraph updates
 * while suppressing player command inputs.
 */
public class EnemyTurnState implements GameState {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String STATE_NAME = "ENEMY_TURN";

    private boolean turnComplete;

    public EnemyTurnState() {
        this.turnComplete = false;
    }

    @Override
    public void enter(RunState state) {
        this.turnComplete = false;
    }

    @Override
    public void update(RunState state, TurnEngine engine) {
        // Enemy decision-making and attacks are handled during turn resolution
        this.turnComplete = true;
    }

    @Override
    public void exit(RunState state) {
        this.turnComplete = false;
    }

    public boolean isTurnComplete() {
        return turnComplete;
    }

    public void setTurnComplete(boolean turnComplete) {
        this.turnComplete = turnComplete;
    }

    @Override
    public String getStateName() {
        return STATE_NAME;
    }

    @Override
    public boolean acceptsPlayerInput() {
        // Player inputs are blocked while enemies are resolving actions
        return false;
    }
}
