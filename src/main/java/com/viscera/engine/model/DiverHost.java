package com.viscera.engine.model;

import java.io.Serial;

/**
 * Diver Host: Heavy aquatic suit.
 * Passive Waterwalk (immune to Deep Water hazards).
 * Active: Hydro Blast (3-turn cooldown, 90% map knowledge).
 */
public class DiverHost extends Host {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final int BASE_HP = 56;
    public static final int LIFE_DRAIN_PER_TURN = 1;
    public static final int HYDRO_COOLDOWN = 3;
    public static final float BASE_ACCURACY = 0.90f;
    public static final int BASIC_ATTACK_DAMAGE = 6;
    public static final int BASIC_ATTACK_RANGE = 1;
    public static final String DRAWBACK = "Heavy suit: slow stride; passive Waterwalk";
    public static final String SIGNATURE_ABILITY = "Hydro Blast";

    public DiverHost(Position pos) {
        this("diver_" + System.identityHashCode(pos), pos, 0);
    }

    public DiverHost(String id, Position pos) {
        this(id, pos, 0);
    }

    public DiverHost(String id, Position pos, int homeSectionIndex) {
        super(id, "Diver", pos, BASE_HP, LIFE_DRAIN_PER_TURN, HYDRO_COOLDOWN,
                BASE_ACCURACY, BASIC_ATTACK_DAMAGE, BASIC_ATTACK_RANGE,
                SIGNATURE_ABILITY, DRAWBACK);
        this.homeSectionIndex = homeSectionIndex;
    }

    @Override
    public boolean isWaterwalk() {
        return true;
    }

    @Override
    public void applyTurnDrain() {
        takeDamage(LIFE_DRAIN_PER_TURN);
    }
}
