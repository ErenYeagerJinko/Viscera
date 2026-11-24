package com.viscera.client.ui.render;

import com.viscera.client.ui.render.TopDownRenderer.Cell;
import java.util.ArrayList;
import java.util.List;

/**
 * Works out what the map should show between two views of the floor: which
 * believed tiles sit on the edge of what is known, which tiles changed look,
 * and which tile turned out to be a lie. Plain data, no drawing, so it can be
 * tested without a screen.
 */
final class BeliefChanges {

    /** Side bits for {@link #frontier}: the verified neighbour is to the right. */
    static final int RIGHT = 1;
    /** The verified neighbour is to the left. */
    static final int LEFT = 2;
    /** The verified neighbour is below. */
    static final int DOWN = 4;
    /** The verified neighbour is above. */
    static final int UP = 8;

    private BeliefChanges() {
    }

    /**
     * Lays cells out on a grid by position.
     *
     * @param width  columns
     * @param height rows
     * @param cells  cells with distinct, in-bounds positions
     * @return the grid, with null for unknown tiles
     */
    static Cell[][] grid(int width, int height, List<Cell> cells) {
        Cell[][] grid = new Cell[height][width];
        for (Cell cell : cells) {
            grid[cell.y()][cell.x()] = cell;
        }
        return grid;
    }

    /**
     * Finds believed tiles that touch verified ground, packed as x, y, sides
     * triples where sides is a mix of {@link #RIGHT}, {@link #LEFT}, {@link #DOWN}, {@link #UP}.
     *
     * @param grid the floor's cells by position
     * @return the packed frontier
     */
    static int[] frontier(Cell[][] grid) {
        List<Integer> packed = new ArrayList<>();
        for (int y = 0; y < grid.length; y++) {
            for (int x = 0; x < grid[y].length; x++) {
                Cell cell = grid[y][x];
                if (cell == null || !cell.believed()) {
                    continue;
                }
                int sides = (verified(grid, x + 1, y) ? RIGHT : 0) | (verified(grid, x - 1, y) ? LEFT : 0)
                        | (verified(grid, x, y + 1) ? DOWN : 0) | (verified(grid, x, y - 1) ? UP : 0);
                if (sides != 0) {
                    packed.add(x);
                    packed.add(y);
                    packed.add(sides);
                }
            }
        }
        return toArray(packed);
    }

    private static boolean verified(Cell[][] grid, int x, int y) {
        return y >= 0 && y < grid.length && x >= 0 && x < grid[y].length && grid[y][x] != null
                && !grid[y][x].believed();
    }

    /**
     * The tiles whose look changed, packed as x, y, developed triples, where
     * developed is 1 when a remembered tile became verified and 0 otherwise
     * (a tile fading back into memory, or one seen for the first time).
     *
     * @param before the previous view, by position
     * @param after  the new view's cells
     * @return the packed changes
     */
    static int[] changed(Cell[][] before, List<Cell> after) {
        List<Integer> packed = new ArrayList<>();
        for (Cell cell : after) {
            Cell old = before[cell.y()][cell.x()];
            if (old != null && old.believed() == cell.believed() && old.terrain() == cell.terrain()) {
                continue;
            }
            packed.add(cell.x());
            packed.add(cell.y());
            packed.add(old != null && old.believed() && !cell.believed() ? 1 : 0);
        }
        return toArray(packed);
    }

    /**
     * The tiles that turned out to be lies: remembered as one thing, now seen
     * to be another, on a turn the server says a lie was caught. Packed as x, y pairs.
     *
     * @param before    the previous view, by position
     * @param after     the new view's cells
     * @param lieCaught whether the server reported a caught lie this turn
     * @return the packed lie tiles, empty when no lie was caught
     */
    static int[] lies(Cell[][] before, List<Cell> after, boolean lieCaught) {
        if (!lieCaught) {
            return new int[0];
        }
        List<Integer> packed = new ArrayList<>();
        for (Cell cell : after) {
            Cell old = before[cell.y()][cell.x()];
            if (old != null && old.believed() && !cell.believed() && old.terrain() != cell.terrain()) {
                packed.add(cell.x());
                packed.add(cell.y());
            }
        }
        return toArray(packed);
    }

    private static int[] toArray(List<Integer> values) {
        int[] out = new int[values.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = values.get(i);
        }
        return out;
    }
}
