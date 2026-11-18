package com.viscera.engine.model;

import java.io.Serial;

public class BomberEnemy extends Enemy {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final int BASE_HP = 8;
    public static final int BASE_POWER = 10;
    public static final int BASE_DETECTION_RADIUS = 4;
    public static final int BUDGET_COST = 50;

    public BomberEnemy(Position pos) {
        this("bomber_" + System.identityHashCode(pos), pos);
    }

    public BomberEnemy(String id, Position pos) {
        super(id, "Bomber", pos, BASE_HP, BASE_POWER, BASE_DETECTION_RADIUS, BUDGET_COST);
    }

    @Override
    public boolean canActThisTurn(int turnCount) {
        // GDD §4.2: Chases at full speed; detonates 3x3 when reaching player
        return true;
    }
}


