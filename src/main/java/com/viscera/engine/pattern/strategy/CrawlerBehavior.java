package com.viscera.engine.pattern.strategy;

import com.viscera.engine.model.CrawlerEnemy;
import com.viscera.engine.model.Direction;
import com.viscera.engine.model.Enemy;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.Tile;

import java.io.Serial;

/**
 * Strategy implementation for CrawlerEnemy AI.
 * Patrols linearly back and forth along corridors, reversing direction upon hitting walls.
 * When alerted by player proximity, relentlessly chases the player at half speed.
 */
public class CrawlerBehavior implements EnemyBehavior {
    @Serial
    private static final long serialVersionUID = 1L;

    public CrawlerBehavior() {
    }

    @Override
    public Position decideNextMove(Enemy enemy, Position playerPos, GameBoard board) {
        if (enemy == null || board == null || enemy.getPosition() == null) {
            return (enemy != null) ? enemy.getPosition() : null;
        }

        Floor floor = board.getCurrentFloor();
        Position current = enemy.getPosition();

        // 1. Alert Chase Mode if player is within detection radius
        if (playerPos != null && isPlayerDetected(enemy, playerPos)) {
            enemy.setAlerted(true);
            return findStepTowards(current, playerPos, floor, board);
        }

        // 2. Linear Corridor Patrol Mode
        if (enemy instanceof CrawlerEnemy crawler) {
            Direction patrolDir = crawler.getPatrolDirection();
            Position nextPatrolPos = current.add(patrolDir);

            if (isPassable(nextPatrolPos, floor, board)) {
                return nextPatrolPos;
            }

            // Hit a wall or obstacle -> reverse direction
            crawler.reversePatrolDirection();
            Position reversedPos = current.add(crawler.getPatrolDirection());

            if (isPassable(reversedPos, floor, board)) {
                return reversedPos;
            }
        }

        return current;
    }

    private Position findStepTowards(Position from, Position target, Floor floor, GameBoard board) {
        int bestDist = from.manhattanDistance(target);
        Position bestPos = from;

        for (Direction dir : Direction.values()) {
            if (dir == Direction.NONE) continue;
            Position candidate = from.add(dir);
            if (isPassable(candidate, floor, board)) {
                int dist = candidate.manhattanDistance(target);
                if (dist < bestDist) {
                    bestDist = dist;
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
