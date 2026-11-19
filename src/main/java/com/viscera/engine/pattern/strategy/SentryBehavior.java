package com.viscera.engine.pattern.strategy;

import com.viscera.engine.model.Direction;
import com.viscera.engine.model.Enemy;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.SentryEnemy;
import com.viscera.engine.model.Tile;

import java.io.Serial;

/**
 * Strategy implementation for SentryEnemy AI.
 * Remains stationary, periodically rotating its vision cone.
 * If the player crosses its direct line of sight within beam range (5 tiles),
 * it charges and discharges a straight-line laser attack.
 */
public class SentryBehavior implements EnemyBehavior {
    @Serial
    private static final long serialVersionUID = 1L;

    public SentryBehavior() {
    }

    @Override
    public Position decideNextMove(Enemy enemy, Position playerPos, GameBoard board) {
        if (enemy == null || enemy.getPosition() == null) {
            return null;
        }

        Position current = enemy.getPosition();
        if (!(enemy instanceof SentryEnemy sentry) || board == null) {
            return current;
        }

        Floor floor = board.getCurrentFloor();
        Direction facing = sentry.getFacingDirection();

        // 1. Check if player lies along current facing direction line of sight
        Position playerInLineOfSight = checkLineOfSight(current, facing, playerPos, floor);
        if (playerInLineOfSight != null) {
            sentry.setAlerted(true);
            sentry.setBeamCharged(true);
            sentry.setTelegraphedAttackTile(playerInLineOfSight);
            return current; // Stationary turret fires from current position
        }

        // 2. If already charged from previous turn, release beam along facing direction
        if (sentry.isBeamCharged()) {
            sentry.setBeamCharged(false);
            sentry.setTelegraphedAttackTile(null);
        }

        // 3. Rotate vision cone clockwise when no target in sight
        sentry.rotateClockwise();
        sentry.setAlerted(false);

        // Check new line of sight immediately after rotating
        Position newTarget = checkLineOfSight(current, sentry.getFacingDirection(), playerPos, floor);
        if (newTarget != null) {
            sentry.setBeamCharged(true);
            sentry.setTelegraphedAttackTile(newTarget);
        }

        return current;
    }

    private Position checkLineOfSight(Position from, Direction facing, Position playerPos, Floor floor) {
        if (from == null || facing == null || playerPos == null || floor == null) {
            return null;
        }

        Position check = from;
        for (int i = 1; i <= SentryEnemy.BEAM_RANGE; i++) {
            check = check.add(facing);
            if (!floor.inBounds(check)) {
                break;
            }
            Tile tile = floor.getTile(check);
            if (tile == null || tile.getActualType().isBlocksVision()) {
                break; // Wall obstructs vision beam
            }
            if (check.equals(playerPos)) {
                return playerPos; // Player spotted directly in line of sight
            }
        }

        return null;
    }
}
