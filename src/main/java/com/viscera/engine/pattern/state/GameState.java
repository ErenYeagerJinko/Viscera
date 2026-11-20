package com.viscera.engine.pattern.state;

import com.viscera.engine.model.RunState;
import com.viscera.engine.turn.TurnEngine;

import java.io.Serializable;

/**
 * State pattern interface for the overarching game flow and turn lifecycle state machine.
 * Encapsulates distinct game phases (Preview, PlayerTurn, EnemyTurn, Hostless,
 * FloorComplete, GameOver), managing state transitions and input permissions.
 */
public interface GameState extends Serializable {

    /**
     * Hook invoked upon entering this state.
     *
     * @param state active run state
     */
    void enter(RunState state);

    /**
     * Executes periodic or turn-based simulation logic within this state.
     *
     * @param state  active run state
     * @param engine turn simulation engine
     */
    void update(RunState state, TurnEngine engine);

    /**
     * Hook invoked when transitioning out of this state.
     *
     * @param state active run state
     */
    void exit(RunState state);

    /**
     * Returns the identifying human-readable name of the state.
     *
     * @return state name
     */
    String getStateName();

    /**
     * Indicates whether the game accepts player input (movement/abilities) during this state.
     *
     * @return true if player commands are permitted
     */
    default boolean acceptsPlayerInput() {
        return false;
    }
}
