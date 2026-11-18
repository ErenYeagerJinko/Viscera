package com.viscera.engine.model;

import java.io.Serial;

public class HunterEnemy extends Enemy {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final int BASE_HP = 18;
    public static final int BASE_POWER = 5;
    public static final int BASE_DETECTION_RADIUS = 6;
    public static final int BUDGET_COST = 60;

    public HunterEnemy(Position pos) {
        this("hunter_" + System.identityHashCode(pos), pos);
    }

    public HunterEnemy(String id, Position pos) {
        super(id, "Hunter", pos, BASE_HP, BASE_POWER, BASE_DETECTION_RADIUS, BUDGET_COST);
    }

    @Override
    public boolean canActThisTurn(int turnCount) {
        // GDD §4.2: Chases relentlessly at full speed with A* toward the player's last verified position
        return true;
    }
}


