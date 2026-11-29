package com.viscera.engine.model;

import java.io.Serial;

/**
 * Spitter Enemy: Acid-spewing beast.
 * Every 3 turns uses Acid Spit (AoE) so stepping on neighboring tiles deals damage.
 */
public class SpitterEnemy extends Enemy {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final int BASE_HP = 26;
    public static final int BASE_POWER = 5;
    public static final int BASE_DETECTION_RADIUS = 6;
    public static final int BUDGET_COST = 45;

    public SpitterEnemy(Position pos) {
        this("spitter_" + System.identityHashCode(pos), pos);
    }

    public SpitterEnemy(String id, Position pos) {
        super(id, "Spitter", pos, BASE_HP, BASE_POWER, BASE_DETECTION_RADIUS, BUDGET_COST);
    }

    @Override
    public boolean canActThisTurn(int turnCount) {
        return alive && turnCount % 2 == 0;
    }
}
