package com.viscera.engine.pattern.strategy;

import com.viscera.engine.model.CrawlerEnemy;
import com.viscera.engine.model.Direction;
import com.viscera.engine.model.Enemy;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.Tile;
import com.viscera.engine.model.WardenBossEnemy;

import java.io.Serial;
import java.util.ArrayList;
import java.util.List;

/**
 * Strategy implementation for the Floor 6 final boss: The Warden.
 * Orchestrates multi-phase boss mechanics across three distinct tiers:
 * - Phase 1: Summons Crawler reinforcements on an interval, closes distance steadily.
 * - Phase 2: Casts 3x3 kinetic suppression zones around the player.
 * - Phase 3: Enters desperate frenzy mode with accelerated strikes and relentless pursuit.
 */
public class WardenBossBehavior implements EnemyBehavior {
    @Serial
    private static final long serialVersionUID = 1L;

    public WardenBossBehavior() {
    }

    @Override
    public Position decideNextMove(Enemy enemy, Position playerPos, GameBoard board) {
        if (enemy == null || enemy.getPosition() == null) {
            return null;
        }

        Position current = enemy.getPosition();
        if (!(enemy instanceof WardenBossEnemy warden) || playerPos == null || board == null) {
            return current;
        }

        Floor floor = board.getCurrentFloor();
        int phase = warden.getCurrentPhase();

        // 1. Phase 1: Periodic Minion Spawning
        if (phase == 1) {
            warden.decrementAddSpawnTimer();
            if (warden.canSpawnAdds()) {
                spawnCrawlerAdd(warden, floor, board);
                warden.resetAddSpawnTimer();
            }
        }

        // 2. Phase 2: Kinetic Suppression Zones
        if (phase == 2) {
            warden.clearSuppressionZones();
            // Cast 3x3 suppression zone centered on player's current location
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    Position zoneTile = new Position(playerPos.getX() + dx, playerPos.getY() + dy);
                    if (floor.inBounds(zoneTile)) {
                        warden.addSuppressionZone(zoneTile);
                    }
                }
            }
        }

        // 3. Movement Execution: Step toward player
        Position nextStep = findStepTowards(current, playerPos, floor, board);
        warden.setTelegraphedMove(nextStep);

        // If adjacent to player, telegraph strike on player tile
        if (nextStep.manhattanDistance(playerPos) <= 1) {
            warden.setTelegraphedAttackTile(playerPos);
        } else {
            warden.setTelegraphedAttackTile(null);
        }

        return nextStep;
    }

    private void spawnCrawlerAdd(WardenBossEnemy warden, Floor floor, GameBoard board) {
        Position bossPos = warden.getPosition();
        for (Direction dir : Direction.values()) {
            if (dir == Direction.NONE) continue;
            Position spawnPos = bossPos.add(dir);
            if (floor.inBounds(spawnPos)) {
                Tile tile = floor.getTile(spawnPos);
                if (tile != null && tile.getActualType().isPassable() && !board.isOccupied(spawnPos)) {
                    CrawlerEnemy add = new CrawlerEnemy("warden_minion_" + System.identityHashCode(spawnPos), spawnPos);
                    board.addEntity(add);
                    break;
                }
            }
        }
    }

    private Position findStepTowards(Position from, Position target, Floor floor, GameBoard board) {
        int bestDist = from.manhattanDistance(target);
        Position bestPos = from;

        for (Direction dir : Direction.values()) {
            if (dir == Direction.NONE) continue;
            Position candidate = from.add(dir);
            if (floor.inBounds(candidate)) {
                Tile tile = floor.getTile(candidate);
                if (tile != null && tile.getActualType().isPassable() && !board.isOccupied(candidate)) {
                    int dist = candidate.manhattanDistance(target);
                    if (dist < bestDist) {
                        bestDist = dist;
                        bestPos = candidate;
                    }
                }
            }
        }

        return bestPos;
    }
}
