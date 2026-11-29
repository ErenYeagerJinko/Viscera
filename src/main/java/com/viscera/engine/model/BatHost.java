package com.viscera.engine.model;

import java.io.Serial;

public class BatHost extends Host {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final int BASE_HP = 36;
    public static final int LIFE_DRAIN_PER_TURN = 1;
    public static final int MOVES_PER_DRAIN = 2;
    public static final int ECHO_COOLDOWN = 5;
    public static final float BASE_ACCURACY = 0.80f;
    public static final int BASIC_ATTACK_DAMAGE = 4;
    public static final int BASIC_ATTACK_RANGE = 1;
    public static final String DRAWBACK = "Light sensitivity: hazard damage doubled";

    public static final String SIGNATURE_ABILITY = "Echo";
    public static final int ECHO_RADIUS = 5;

    public BatHost(Position pos) {
        this("bat_" + System.identityHashCode(pos), pos, 0);
    }

    public BatHost(String id, Position pos) {
        this(id, pos, 0);
    }

    public BatHost(String id, Position pos, int homeSectionIndex) {
        super(id, "Bat", pos, BASE_HP, LIFE_DRAIN_PER_TURN, ECHO_COOLDOWN,
                BASE_ACCURACY, BASIC_ATTACK_DAMAGE, BASIC_ATTACK_RANGE,
                SIGNATURE_ABILITY, DRAWBACK);
        this.homeSectionIndex = homeSectionIndex;
        this.movesPerLifeDrain = MOVES_PER_DRAIN;
    }

    @Override
    public void applyTurnDrain() {
        // Bat drains 1 life every 2 moves via onHostMove()
    }

    public void takeHazardDamage(int amount) {
        // Drawback: hazard damage doubled
        takeDamage(amount * 2);
    }
}
