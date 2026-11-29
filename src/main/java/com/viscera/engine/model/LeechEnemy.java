package com.viscera.engine.model;

import java.io.Serial;

/**
 * Leech Enemy: Parasitic drain creature.
 * Every 3 turns uses Life Siphon to drain HP from the player and heal itself.
 */
public class LeechEnemy extends Enemy {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final int BASE_HP = 24;
    public static final int BASE_POWER = 4;
    public static final int BASE_DETECTION_RADIUS = 5;
    public static final int BUDGET_COST = 35;

    public LeechEnemy(Position pos) {
        this("leech_" + System.identityHashCode(pos), pos);
    }

    public LeechEnemy(String id, Position pos) {
        super(id, "Leech", pos, BASE_HP, BASE_POWER, BASE_DETECTION_RADIUS, BUDGET_COST);
    }

    @Override
    public boolean canActThisTurn(int turnCount) {
        return alive && turnCount % 2 == 0;
    }
}
