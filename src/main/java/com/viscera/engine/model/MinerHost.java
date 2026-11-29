package com.viscera.engine.model;

import java.io.Serial;

/**
 * Miner Host: Armored drill operator.
 * Active: Seismic Slam (3-turn cooldown, 81% map knowledge) — deals AoE damage
 * to all enemies in the surrounding 3x3 tiles.
 */
public class MinerHost extends Host {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final int BASE_HP = 52;
    public static final int LIFE_DRAIN_PER_TURN = 1;
    public static final int SEISMIC_COOLDOWN = 3;
    public static final float BASE_ACCURACY = 0.81f;
    public static final int BASIC_ATTACK_DAMAGE = 7;
    public static final int BASIC_ATTACK_RANGE = 1;
    public static final String DRAWBACK = "Heavy drill rig: 1 HP drain per turn";
    public static final String SIGNATURE_ABILITY = "Seismic Slam";

    public MinerHost(Position pos) {
        this("miner_" + System.identityHashCode(pos), pos, 0);
    }

    public MinerHost(String id, Position pos) {
        this(id, pos, 0);
    }

    public MinerHost(String id, Position pos, int homeSectionIndex) {
        super(id, "Miner", pos, BASE_HP, LIFE_DRAIN_PER_TURN, SEISMIC_COOLDOWN,
                BASE_ACCURACY, BASIC_ATTACK_DAMAGE, BASIC_ATTACK_RANGE,
                SIGNATURE_ABILITY, DRAWBACK);
        this.homeSectionIndex = homeSectionIndex;
    }

    @Override
    public void applyTurnDrain() {
        takeDamage(LIFE_DRAIN_PER_TURN);
    }
}
