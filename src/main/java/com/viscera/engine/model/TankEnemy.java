package com.viscera.engine.model;

import java.io.Serial;

/**
 * Tank Enemy: Heavily armored mech.
 * Every 3 turns fires a Heavy Cannon shot for high damage.
 */
public class TankEnemy extends Enemy {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final int BASE_HP = 60;
    public static final int BASE_POWER = 8;
    public static final int HEAVY_CANNON_BONUS = 4;
    public static final int BASE_DETECTION_RADIUS = 5;
    public static final int BUDGET_COST = 65;

    public TankEnemy(Position pos) {
        this("tank_" + System.identityHashCode(pos), pos);
    }

    public TankEnemy(String id, Position pos) {
        super(id, "Tank", pos, BASE_HP, BASE_POWER, BASE_DETECTION_RADIUS, BUDGET_COST);
    }

    @Override
    public boolean canActThisTurn(int turnCount) {
        return alive && turnCount % 2 == 0;
    }
}
