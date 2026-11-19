package com.viscera.engine.turn;

/**
 * Enumeration of distinct phases within the turn simulation state machine.
 * Progression:
 * PREVIEW -> PLAYER_INPUT -> PLAYER_ACTION -> HAZARD_TICK -> ENEMY_ACTION -> POST_TURN_CHECK -> (next turn)
 */
public enum TurnPhase {
    /**
     * Memory preview countdown before player actions commence in a newly entered section.
     */
    PREVIEW,

    /**
     * Engine awaits player input (move, attack, ability, eject, or recall command).
     */
    PLAYER_INPUT,

    /**
     * Resolves the player's submitted command (movement, attack execution, ability activation).
     */
    PLAYER_ACTION,

    /**
     * Discharges environmental hazards, persistent gas vents, and step traps.
     */
    HAZARD_TICK,

    /**
     * Executes enemy AI behaviors, telegraph updates, movement pathfinding, and attacks.
     */
    ENEMY_ACTION,

    /**
     * End-of-turn housekeeping: host life drain, cooldown decrements, hostless timer checks,
     * win/loss condition evaluation.
     */
    POST_TURN_CHECK;

    /**
     * Computes the subsequent phase in the standard turn execution lifecycle.
     *
     * @return next TurnPhase
     */
    public TurnPhase next() {
        return switch (this) {
            case PREVIEW -> PLAYER_INPUT;
            case PLAYER_INPUT -> PLAYER_ACTION;
            case PLAYER_ACTION -> HAZARD_TICK;
            case HAZARD_TICK -> ENEMY_ACTION;
            case ENEMY_ACTION -> POST_TURN_CHECK;
            case POST_TURN_CHECK -> PLAYER_INPUT;
        };
    }

    public boolean isPlayerPhase() {
        return this == PLAYER_INPUT || this == PLAYER_ACTION;
    }

    public boolean isSimulationPhase() {
        return this == HAZARD_TICK || this == ENEMY_ACTION || this == POST_TURN_CHECK;
    }
}
