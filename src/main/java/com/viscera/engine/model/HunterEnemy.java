package com.viscera.engine.model;

import java.io.Serial;

/**
 * Hunter Enemy: Relentless, aggressive tracker.
 * HP: 18, Attack Power: 5, Detection Radius: 6.
 * Employs direct pursuit of the player's last known position and enters
 * an enraged state when wounded or alerted.
 */
public class HunterEnemy extends Enemy {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final int BASE_HP = 18;
    public static final int BASE_POWER = 5;
    public static final int BASE_DETECTION_RADIUS = 6;
    public static final int BUDGET_COST = 50;

    private Position lastKnownPlayerPosition;
    private boolean enrageMode;

    public HunterEnemy(Position pos) {
        this("hunter_" + System.identityHashCode(pos), pos);
    }

    public HunterEnemy(String id, Position pos) {
        super(id, "Hunter", pos, BASE_HP, BASE_POWER, BASE_DETECTION_RADIUS, BUDGET_COST);
        this.lastKnownPlayerPosition = null;
        this.enrageMode = false;
    }

    public Position getLastKnownPlayerPosition() {
        return lastKnownPlayerPosition;
    }

    public void setLastKnownPlayerPosition(Position lastKnownPlayerPosition) {
        this.lastKnownPlayerPosition = lastKnownPlayerPosition;
    }

    public boolean isEnrageMode() {
        return enrageMode;
    }

    public void setEnrageMode(boolean enrageMode) {
        this.enrageMode = enrageMode;
    }

    @Override
    public void takeDamage(int amount) {
        super.takeDamage(amount);
        // Becomes enraged when attacked or wounded
        if (alive && currentHp <= maxHp / 2) {
            this.enrageMode = true;
        }
    }

    @Override
    public boolean canActThisTurn(int turnCount) {
        return alive;
    }
}
