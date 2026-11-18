package com.viscera.engine.model;

import java.io.Serial;

public class GuardHost extends Host {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final int BASE_HP = 30;
    public static final int LIFE_DRAIN_PER_TURN = 1;
    public static final int BRACE_COOLDOWN = 5;
    public static final float BASE_ACCURACY = 0.70f;
    public static final int BASIC_ATTACK_DAMAGE = 6;
    public static final int BASIC_ATTACK_RANGE = 1;
    public static final String DRAWBACK = "Heavy footsteps: +20% enemy detection range";

    public static final String SIGNATURE_ABILITY = "Brace";
    public static final String ATTACK_ABILITY = "Shockwave";
    public static final int SHOCKWAVE_COOLDOWN = 5;
    public static final int SHOCKWAVE_DAMAGE = 12;

    public GuardHost(Position pos) {
        this("guard_" + System.identityHashCode(pos), pos, 0);
    }

    public GuardHost(String id, Position pos) {
        this(id, pos, 0);
    }

    public GuardHost(String id, Position pos, int homeSectionIndex) {
        super(id, "Guard", pos, BASE_HP, LIFE_DRAIN_PER_TURN, BRACE_COOLDOWN,
                BASE_ACCURACY, BASIC_ATTACK_DAMAGE, BASIC_ATTACK_RANGE,
                SIGNATURE_ABILITY, DRAWBACK);
        this.homeSectionIndex = homeSectionIndex;
        setAttackAbility(ATTACK_ABILITY, SHOCKWAVE_COOLDOWN);
    }

    @Override
    public void applyTurnDrain() {
        takeDamage(LIFE_DRAIN_PER_TURN);
    }
}
