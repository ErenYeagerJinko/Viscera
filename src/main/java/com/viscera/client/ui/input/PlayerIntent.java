package com.viscera.client.ui.input;

/**
 * One command the player wants to send, in the same shape as the API's
 * command request: command type, direction, target tile and ability id.
 * Fields that a command doesn't use are {@code null}.
 *
 * @param commandType for example {@code MOVE}, {@code ATTACK} or {@code ABILITY}
 * @param direction   move direction, or {@code null}
 * @param targetX     target column, or {@code null}
 * @param targetY     target row, or {@code null}
 * @param abilityId   ability to use, or {@code null}
 */
public record PlayerIntent(String commandType, String direction, Integer targetX, Integer targetY, String abilityId) {

    /**
     * Intent for an action that needs no target, such as a move or skip.
     *
     * @param action the action
     * @return the intent
     */
    public static PlayerIntent of(GameAction action) {
        return new PlayerIntent(action.commandType(), action.direction(), null, null, null);
    }

    /**
     * Intent to attack a tile.
     *
     * @param x target column
     * @param y target row
     * @return the intent
     */
    public static PlayerIntent attack(int x, int y) {
        return new PlayerIntent(GameAction.ATTACK.commandType(), null, x, y, null);
    }

    /**
     * Intent to use an ability, optionally on a target tile.
     *
     * @param abilityId the ability
     * @param target    the target, or {@code null} for abilities without a target
     * @return the intent
     */
    public static PlayerIntent ability(String abilityId, TargetCandidate target) {
        return new PlayerIntent(GameAction.ABILITY.commandType(), null,
                target == null ? null : target.x(), target == null ? null : target.y(), abilityId);
    }
}
