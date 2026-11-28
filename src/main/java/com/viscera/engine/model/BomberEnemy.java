package com.viscera.engine.model;

import java.io.Serial;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Bomber Enemy: Fast, volatile threat.
 * HP: 8, Attack Power: 10, Detection Radius: 4.
 * Moves toward the player and detonates in a 3x3 radius (range 1) upon collision or death.
 */
public class BomberEnemy extends Enemy {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final int BASE_HP = 16;
    public static final int BASE_POWER = 10;
    public static final int BASE_DETECTION_RADIUS = 4;
    public static final int BUDGET_COST = 35;
    public static final int EXPLOSION_RANGE = 1; // 3x3 bounding area centered on position

    private boolean primed;
    private boolean detonated;

    public BomberEnemy(Position pos) {
        this("bomber_" + System.identityHashCode(pos), pos);
    }

    public BomberEnemy(String id, Position pos) {
        super(id, "Bomber", pos, BASE_HP, BASE_POWER, BASE_DETECTION_RADIUS, BUDGET_COST);
        this.primed = false;
        this.detonated = false;
    }

    public boolean isPrimed() {
        return primed;
    }

    public void setPrimed(boolean primed) {
        this.primed = primed;
    }

    public boolean isDetonated() {
        return detonated;
    }

    public void setDetonated(boolean detonated) {
        this.detonated = detonated;
    }

    /**
     * Calculates the 3x3 explosion area (all tiles with Chebyshev distance <= 1).
     *
     * @return list of positions affected by detonation
     */
    public List<Position> getExplosionArea() {
        if (position == null) {
            return Collections.emptyList();
        }
        List<Position> area = new ArrayList<>(9);
        for (int dx = -EXPLOSION_RANGE; dx <= EXPLOSION_RANGE; dx++) {
            for (int dy = -EXPLOSION_RANGE; dy <= EXPLOSION_RANGE; dy++) {
                area.add(new Position(position.getX() + dx, position.getY() + dy));
            }
        }
        return Collections.unmodifiableList(area);
    }

    /**
     * Triggers detonation, setting current HP to 0 and marking alive as false.
     */
    public void detonate() {
        if (!detonated) {
            this.detonated = true;
            this.currentHp = 0;
            this.alive = false;
        }
    }

    @Override
    public void takeDamage(int amount) {
        super.takeDamage(amount);
        if (!alive && !detonated) {
            detonate();
        }
    }

    @Override
    public boolean canActThisTurn(int turnCount) {
        return alive && !detonated;
    }
}
