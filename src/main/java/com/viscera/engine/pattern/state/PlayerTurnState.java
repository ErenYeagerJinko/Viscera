package com.viscera.engine.pattern.state;

import com.viscera.engine.model.RunState;
import com.viscera.engine.pattern.command.Command;
import com.viscera.engine.turn.TurnEngine;

import java.io.Serial;

/**
 * Concrete state representing the player's active decision-making turn.
 * Accepts and validates player movement, melee attacks, ability activations,
 * ejection commands, and memory recalls.
 */
public class PlayerTurnState implements GameState {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String STATE_NAME = "PLAYER_TURN";

    private boolean actionExecuted;
    private Command pendingCommand;

    public PlayerTurnState() {
        this.actionExecuted = false;
        this.pendingCommand = null;
    }

    @Override
    public void enter(RunState state) {
        this.actionExecuted = false;
        this.pendingCommand = null;
    }

    @Override
    public void update(RunState state, TurnEngine engine) {
        if (pendingCommand != null && engine != null) {
            engine.executeTurn(pendingCommand);
            this.actionExecuted = true;
            this.pendingCommand = null;
        }
    }

    @Override
    public void exit(RunState state) {
        this.pendingCommand = null;
    }

    public void queueCommand(Command command) {
        this.pendingCommand = command;
    }

    public boolean hasActionExecuted() {
        return actionExecuted;
    }

    public void setActionExecuted(boolean actionExecuted) {
        this.actionExecuted = actionExecuted;
    }

    @Override
    public String getStateName() {
        return STATE_NAME;
    }

    @Override
    public boolean acceptsPlayerInput() {
        return !actionExecuted;
    }
}
