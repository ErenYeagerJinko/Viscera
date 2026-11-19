package com.viscera.engine.pattern.strategy;

import com.viscera.engine.model.BomberEnemy;
import com.viscera.engine.model.Direction;
import com.viscera.engine.model.Enemy;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.Tile;

import java.io.Serial;

/**
 * Strategy implementation for BomberEnemy AI.
 * Relentlessly seeks out the player, closing distance aggressively.
 * Upon reaching adjacency (distance <= 1), primes its biological fuse
 * and detonates in a 3x3 blast area.
 */
public class BomberBehavior implements EnemyBehavior {
    @Serial
    private static final long serialVersionUID = 1L;

    public BomberBehavior() {
    }

    @Override
    public Position decideNextMove(Enemy enemy, Position playerPos, GameBoard board) {
        if (enemy == null || enemy.getPosition() == null) {
            return null;
        }

        Position current = enemy.getPosition();
        if (playerPos == null || board == null) {
            return current;
        }

        BomberEnemy bomber = (enemy instanceof BomberEnemy b) ? b : null;
        Floor floor = board.getCurrentFloor();
        int dist = current.manhattanDistance(playerPos);

        // 1. If adjacent or in contact, prime and detonate
        if (dist <= 1) {
            if (bomber != null) {
                bomber.setPrimed(true);
                bomber.setAlerted(true);
            }
            return current;
        }

        // 2. Aggressive pursuit towards player
        enemy.setAlerted(true);
        Position bestStep = findStepTowards(current, playerPos, floor, board);

        // If next step places bomber adjacent to player, prime fuse
        if (bomber != null && bestStep.manhattanDistance(playerPos) <= 1) {
            bomber.setPrimed(true);
        }

        return bestStep;
    }

    private Position findStepTowards(Position from, Position target, Floor floor, GameBoard board) {
        int bestDist = from.manhattanDistance(target);
        Position bestPos = from;

        for (Direction dir : Direction.values()) {
            if (dir == Direction.NONE) continue;
            Position candidate = from.add(dir);

            if (isPassable(candidate, floor, board)) {
                int d = candidate.manhattanDistance(target);
                if (d < bestDist) {
                    bestDist = d;
                    bestPos = candidate;
                }
            }
        }

        return bestPos;
    }

    private boolean isPassable(Position pos, Floor floor, GameBoard board) {
        if (!floor.inBounds(pos)) {
            return false;
        }
        Tile tile = floor.getTile(pos);
        if (tile == null || !tile.getActualType().isPassable()) {
            return false;
        }
        return !board.isOccupied(pos);
    }
}
