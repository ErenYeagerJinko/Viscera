package com.viscera.engine.model;

import java.io.Serial;

public class WardenBossEnemy extends Enemy {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final int BASE_HP = 60;
    public static final int BASE_POWER = 8;
    public static final int BASE_DETECTION_RADIUS = 10;
    public static final int BUDGET_COST = 0;

    public WardenBossEnemy(Position pos) {
        this("warden_" + System.identityHashCode(pos), pos);
    }

    public WardenBossEnemy(String id, Position pos) {
        super(id, "Warden", pos, BASE_HP, BASE_POWER, BASE_DETECTION_RADIUS, BUDGET_COST);
    }

    @Override
    public boolean canActThisTurn(int turnCount) {
        // GDD §4.2: Warden acts according to phase schedule
        return true;
    }
}


