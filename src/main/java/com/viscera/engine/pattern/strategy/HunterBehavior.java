package com.viscera.engine.pattern.strategy;

import com.viscera.engine.model.Direction;
import com.viscera.engine.model.Enemy;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.HunterEnemy;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.Tile;

import java.io.Serial;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Strategy implementation for HunterEnemy AI.
 * Employs A* pathfinding to relentlessly hunt down the player's last known position.
 * When player is spotted within detection radius (6 tiles), caches player coordinate
 * and pursues aggressively. Enraged mode accelerates tracking.
 */
public class HunterBehavior implements EnemyBehavior {
    @Serial
    private static final long serialVersionUID = 1L;

    public HunterBehavior() {
    }

    @Override
    public Position decideNextMove(Enemy enemy, Position playerPos, GameBoard board) {
        if (enemy == null || enemy.getPosition() == null) {
            return null;
        }

        Position current = enemy.getPosition();
        if (board == null) {
            return current;
        }

        HunterEnemy hunter = (enemy instanceof HunterEnemy h) ? h : null;
        Floor floor = board.getCurrentFloor();

        // 1. Update last known position if player is currently detected
        if (playerPos != null && isPlayerDetected(enemy, playerPos)) {
            enemy.setAlerted(true);
            if (hunter != null) {
                hunter.setLastKnownPlayerPosition(playerPos);
            }
        }

        // Determine destination target (live player or cached last known location)
        Position target = null;
        if (playerPos != null && isPlayerDetected(enemy, playerPos)) {
            target = playerPos;
        } else if (hunter != null && hunter.getLastKnownPlayerPosition() != null) {
            target = hunter.getLastKnownPlayerPosition();
            // If already at last known position and player is not there, clear cache
            if (current.equals(target)) {
                hunter.setLastKnownPlayerPosition(null);
                enemy.setAlerted(false);
                return current;
            }
        }

        if (target == null) {
            return current;
        }

        // 2. Compute next step via A* pathfinding towards target
        Position nextStep = findAStarStep(current, target, floor, board);
        return (nextStep != null) ? nextStep : current;
    }

    private Position findAStarStep(Position start, Position goal, Floor floor, GameBoard board) {
        if (start.equals(goal)) {
            return start;
        }

        PriorityQueue<Node> openSet = new PriorityQueue<>(Comparator.comparingInt(n -> n.fScore));
        Map<Position, Integer> gScore = new HashMap<>();
        Map<Position, Position> cameFrom = new HashMap<>();
        Set<Position> closedSet = new HashSet<>();

        openSet.add(new Node(start, 0, start.manhattanDistance(goal)));
        gScore.put(start, 0);

        while (!openSet.isEmpty()) {
            Node current = openSet.poll();
            Position currentPos = current.pos;

            if (currentPos.equals(goal)) {
                return reconstructFirstStep(cameFrom, currentPos, start);
            }

            closedSet.add(currentPos);

            for (Direction dir : Direction.values()) {
                if (dir == Direction.NONE) continue;
                Position neighbor = currentPos.add(dir);

                if (closedSet.contains(neighbor) || !floor.inBounds(neighbor)) {
                    continue;
                }

                Tile tile = floor.getTile(neighbor);
                if (tile == null || !tile.getActualType().isPassable()) {
                    continue;
                }

                // Disallow moving onto occupied tiles, unless it is the destination goal
                if (!neighbor.equals(goal) && board.isOccupied(neighbor)) {
                    continue;
                }

                int tentativeG = gScore.getOrDefault(currentPos, Integer.MAX_VALUE) + 1;
                if (tentativeG < gScore.getOrDefault(neighbor, Integer.MAX_VALUE)) {
                    cameFrom.put(neighbor, currentPos);
                    gScore.put(neighbor, tentativeG);
                    int h = neighbor.manhattanDistance(goal);
                    openSet.add(new Node(neighbor, tentativeG, tentativeG + h));
                }
            }
        }

        // If direct A* path is fully blocked, attempt greedy Manhattan step
        return fallbackGreedyStep(start, goal, floor, board);
    }

    private Position reconstructFirstStep(Map<Position, Position> cameFrom, Position current, Position start) {
        List<Position> path = new ArrayList<>();
        Position curr = current;
        while (curr != null && !curr.equals(start)) {
            path.add(curr);
            curr = cameFrom.get(curr);
        }
        Collections.reverse(path);
        return path.isEmpty() ? start : path.get(0);
    }

    private Position fallbackGreedyStep(Position from, Position target, Floor floor, GameBoard board) {
        int bestDist = from.manhattanDistance(target);
        Position bestPos = from;

        for (Direction dir : Direction.values()) {
            if (dir == Direction.NONE) continue;
            Position candidate = from.add(dir);
            if (floor.inBounds(candidate)) {
                Tile tile = floor.getTile(candidate);
                if (tile != null && tile.getActualType().isPassable() && !board.isOccupied(candidate)) {
                    int d = candidate.manhattanDistance(target);
                    if (d < bestDist) {
                        bestDist = d;
                        bestPos = candidate;
                    }
                }
            }
        }
        return bestPos;
    }

    private static class Node {
        final Position pos;
        final int gScore;
        final int fScore;

        Node(Position pos, int gScore, int fScore) {
            this.pos = pos;
            this.gScore = gScore;
            this.fScore = fScore;
        }
    }
}
