package com.viscera.client.ui.input;

/**
 * Everything the player can do during a run. Keys, mouse clicks and the
 * on-screen D-pad all end up as one of these.
 */
public enum GameAction {
    /** Move one tile up. */
    MOVE_UP("MOVE", "UP", "Move up"),
    /** Move one tile down. */
    MOVE_DOWN("MOVE", "DOWN", "Move down"),
    /** Move one tile left. */
    MOVE_LEFT("MOVE", "LEFT", "Move left"),
    /** Move one tile right. */
    MOVE_RIGHT("MOVE", "RIGHT", "Move right"),
    /** Pass the turn. */
    SKIP("SKIP", null, "Skip turn"),
    /** Attack the nearest enemy in range. */
    ATTACK("ATTACK", null, "Attack"),
    /** Use the selected host ability. */
    ABILITY("ABILITY", null, "Use ability"),
    /** Leave the current host. */
    EJECT("EJECT", null, "Eject"),
    /** Spend a recall to see the true map. */
    RECALL("RECALL", null, "Recall");

    private final String commandType;
    private final String direction;
    private final String label;

    GameAction(String commandType, String direction, String label) {
        this.commandType = commandType;
        this.direction = direction;
        this.label = label;
    }

    /**
     * The command name sent to the server for this action.
     *
     * @return for example {@code MOVE} or {@code RECALL}
     */
    public String commandType() {
        return commandType;
    }

    /**
     * The move direction sent to the server.
     *
     * @return {@code UP}, {@code DOWN}, {@code LEFT}, {@code RIGHT}, or {@code null} for non-move actions
     */
    public String direction() {
        return direction;
    }

    /**
     * Text shown to the player, for example in the key binding settings.
     *
     * @return a short label
     */
    public String label() {
        return label;
    }

    /**
     * Whether this action is one of the four moves.
     *
     * @return true for the move actions
     */
    public boolean isMove() {
        return direction != null;
    }
}
