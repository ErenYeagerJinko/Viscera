package com.viscera.engine.scoring;

import com.viscera.engine.model.Direction;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.Tile;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;

/**
 * Calculates target par turns for a procedural floor layout.
 * Computes shortest walkable BFS path between start and exit positions,
 * applying a calibrated 1.4x roguelike pathing buffer:
 * Par Turns = ceil(BFS_Distance * 1.4)
 */
public class ParCalculator implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final double PAR_MULTIPLIER = 1.4;
    public static final int MINIMUM_PAR_TURNS = 20;

    public ParCalculator() {
    }

    /**
     * Computes the par turns for the given floor using its configured start and exit coordinates.
     *
     * @param floor floor to evaluate
     * @return recommended target par turn count
     */
    public int calculatePar(Floor floor) {
        Objects.requireNonNull(floor, "floor must not be null");
        return calculatePar(floor, floor.getStartPosition(), floor.getExitPosition());
    }

    /**
     * Computes par turns between explicit start and exit positions.
     *
     * @param floor floor matrix
     * @param start starting coordinate
     * @param exit  exit destination coordinate
     * @return calculated par turns
     */
    public int calculatePar(Floor floor, Position start, Position exit) {
        if (floor == null || start == null || exit == null) {
            return MINIMUM_PAR_TURNS;
        }

        int shortestPath = computeBfsDistance(floor, start, exit);
        if (shortestPath <= 0) {
            // Fallback estimation based on Manhattan distance if BFS is obstructed
            shortestPath = start.manhattanDistance(exit);
        }

        int calculatedPar = (int) Math.ceil(shortestPath * PAR_MULTIPLIER);
        return Math.max(MINIMUM_PAR_TURNS, calculatedPar);
    }

    public int computeBfsDistance(Floor floor, Position start, Position goal) {
        if (start.equals(goal)) {
            return 0;
        }

        Queue<Position> queue = new ArrayDeque<>();
        Map<Position, Integer> distances = new HashMap<>();
        Set<Position> visited = new HashSet<>();

        queue.add(start);
        distances.put(start, 0);
        visited.add(start);

        while (!queue.isEmpty()) {
            Position current = queue.poll();
            int currentDist = distances.get(current);

            if (current.equals(goal)) {
                return currentDist;
            }

            for (Direction dir : Direction.values()) {
                if (dir == Direction.NONE) continue;
                Position next = current.add(dir);

                if (floor.inBounds(next) && !visited.contains(next)) {
                    Tile tile = floor.getTile(next);
                    if (tile != null && (tile.getActualType().isPassable() || next.equals(goal))) {
                        visited.add(next);
                        distances.put(next, currentDist + 1);
                        queue.add(next);
                    }
                }
            }
        }

        return -1; // Unreachable
    }
}
