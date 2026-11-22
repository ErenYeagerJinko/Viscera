package com.viscera.client.ui.input;

import javafx.scene.input.KeyCode;

import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;

/**
 * Turns keyboard, mouse and D-pad input into {@link PlayerIntent}s, so every
 * input method produces the same commands.
 *
 * <p>Attack and targeted abilities pick the nearest enemy in range
 * (Manhattan distance, ties broken by enemy id). An action that can't be
 * performed right now, for example attacking with no enemy in range, maps to
 * nothing instead of sending a command the server would reject.</p>
 */
public class InputMapper {

    private final KeyBindingConfig bindings;

    /**
     * Creates a mapper that uses the given key bindings. Later changes to the
     * bindings are picked up straight away.
     *
     * @param bindings the key bindings
     */
    public InputMapper(KeyBindingConfig bindings) {
        this.bindings = Objects.requireNonNull(bindings, "bindings");
    }

    /**
     * Maps a key press.
     *
     * @param key     the pressed key
     * @param context the current turn
     * @return the intent, or empty if the key isn't bound or the action isn't possible
     */
    public Optional<PlayerIntent> fromKey(KeyCode key, InputContext context) {
        return bindings.actionFor(key).flatMap(action -> fromAction(action, context));
    }

    /**
     * Maps an action from any input source, for example a D-pad or HUD button.
     *
     * @param action  the action
     * @param context the current turn
     * @return the intent, or empty if the action isn't possible right now
     */
    public Optional<PlayerIntent> fromAction(GameAction action, InputContext context) {
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(context, "context");
        return switch (action) {
            case ATTACK -> nearestInRange(context, context.attackRange())
                    .map(t -> PlayerIntent.attack(t.x(), t.y()));
            case ABILITY -> ability(context);
            default -> Optional.of(PlayerIntent.of(action));
        };
    }

    /**
     * Maps a click on a map tile: an adjacent tile moves there, an enemy in
     * range is attacked, the player's own tile skips the turn.
     *
     * @param tileX   clicked column
     * @param tileY   clicked row
     * @param context the current turn
     * @return the intent, or empty if the click doesn't mean anything
     */
    public Optional<PlayerIntent> fromTileClick(int tileX, int tileY, InputContext context) {
        Objects.requireNonNull(context, "context");
        int dx = tileX - context.playerX();
        int dy = tileY - context.playerY();
        Optional<TargetCandidate> enemy = context.enemies().stream()
                .filter(e -> e.x() == tileX && e.y() == tileY)
                .findFirst();
        if (enemy.isPresent()) {
            boolean inRange = context.attackRange() > 0
                    && distance(context, enemy.get()) <= context.attackRange();
            return inRange ? Optional.of(PlayerIntent.attack(tileX, tileY)) : Optional.empty();
        }
        if (dx == 0 && dy == 0) {
            return Optional.of(PlayerIntent.of(GameAction.SKIP));
        }
        return moveFor(dx, dy).map(PlayerIntent::of);
    }

    /**
     * The nearest enemy within a range, for highlighting the attack target.
     *
     * @param context the current turn
     * @param range   range in tiles; 0 or less means nothing is in range
     * @return the target, or empty if none is in range
     */
    public Optional<TargetCandidate> nearestInRange(InputContext context, int range) {
        if (range <= 0) {
            return Optional.empty();
        }
        return context.enemies().stream()
                .filter(e -> distance(context, e) <= range)
                .min(Comparator.<TargetCandidate>comparingInt(e -> distance(context, e))
                        .thenComparing(TargetCandidate::id, Comparator.nullsLast(Comparator.naturalOrder())));
    }

    private Optional<PlayerIntent> ability(InputContext context) {
        if (context.abilityId() == null) {
            return Optional.empty();
        }
        if (!context.abilityTargeted()) {
            return Optional.of(PlayerIntent.ability(context.abilityId(), null));
        }
        return nearestInRange(context, context.abilityRange())
                .map(t -> PlayerIntent.ability(context.abilityId(), t));
    }

    private static Optional<GameAction> moveFor(int dx, int dy) {
        if (dx == 0 && dy == -1) {
            return Optional.of(GameAction.MOVE_UP);
        }
        if (dx == 0 && dy == 1) {
            return Optional.of(GameAction.MOVE_DOWN);
        }
        if (dx == -1 && dy == 0) {
            return Optional.of(GameAction.MOVE_LEFT);
        }
        if (dx == 1 && dy == 0) {
            return Optional.of(GameAction.MOVE_RIGHT);
        }
        return Optional.empty();
    }

    private static int distance(InputContext context, TargetCandidate target) {
        return Math.abs(target.x() - context.playerX()) + Math.abs(target.y() - context.playerY());
    }
}
