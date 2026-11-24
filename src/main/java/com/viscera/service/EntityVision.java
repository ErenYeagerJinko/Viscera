package com.viscera.service;

import com.viscera.engine.model.Floor;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.Tile;

/**
 * Which other actors the parasite can see, so the client is only told about those (GDD App. D.3,
 * FR-S1): enemy and host positions are shown within a vision radius of 6 tiles with line of sight.
 * Telegraphed enemies are shown regardless, since their attack must be visible to be fair.
 */
final class EntityVision {

    /** Vision radius in tiles [P]. */
    static final int RADIUS = 6;

    private EntityVision() {
    }

    /**
     * Whether the target tile is within the radius and nothing that blocks vision lies between.
     * The distance is rounded the usual way for grids (a circle a little fuller than r²), so the
     * edge of view isn't jagged.
     *
     * @param floor  the true floor (walls block sight whatever the host believes)
     * @param eye    where the parasite is, or null when it isn't on the board
     * @param target the tile looked at
     * @return true when the parasite can see it
     */
    static boolean canSee(Floor floor, Position eye, Position target) {
        if (floor == null || eye == null || target == null) {
            return false;
        }
        int dx = target.getX() - eye.getX();
        int dy = target.getY() - eye.getY();
        if (dx * dx + dy * dy > RADIUS * RADIUS + RADIUS) {
            return false;
        }
        if (dx == 0 && dy == 0) {
            return true;
        }
        // walk the line between the two tiles (Bresenham); only the tiles strictly between can block
        int x = eye.getX();
        int y = eye.getY();
        int stepX = Integer.signum(dx);
        int stepY = Integer.signum(dy);
        int ax = Math.abs(dx);
        int ay = Math.abs(dy);
        int error = ax - ay;
        while (true) {
            int twice = 2 * error;
            if (twice > -ay) {
                error -= ay;
                x += stepX;
            }
            if (twice < ax) {
                error += ax;
                y += stepY;
            }
            if (x == target.getX() && y == target.getY()) {
                return true;
            }
            Position between = new Position(x, y);
            if (!floor.inBounds(between)) {
                return false;
            }
            Tile tile = floor.getTile(between);
            if (tile == null || tile.blocksVision()) {
                return false;
            }
        }
    }
}
