package com.viscera.engine.model;

import java.io.Serial;

public class MedicHost extends Host {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final int BASE_HP = 40;
    public static final int LIFE_DRAIN_PER_TURN = 2;
    public static final int MEND_COOLDOWN = 6;
    public static final float BASE_ACCURACY = 0.75f;
    public static final int BASIC_ATTACK_DAMAGE = 2;
    public static final int BASIC_ATTACK_RANGE = 1;
    public static final int MEND_HEAL_AMOUNT = 10;
    public static final String DRAWBACK = "Sluggish pace: cooldown 6 turns";

    public static final String SIGNATURE_ABILITY = "Mend";

    public MedicHost(Position pos) {
        this("medic_" + System.identityHashCode(pos), pos, 0);
    }

    public MedicHost(String id, Position pos) {
        this(id, pos, 0);
    }

    public MedicHost(String id, Position pos, int homeSectionIndex) {
        super(id, "Medic", pos, BASE_HP, LIFE_DRAIN_PER_TURN, MEND_COOLDOWN,
                BASE_ACCURACY, BASIC_ATTACK_DAMAGE, BASIC_ATTACK_RANGE,
                SIGNATURE_ABILITY, DRAWBACK);
        this.homeSectionIndex = homeSectionIndex;
    }

    @Override
    public void applyTurnDrain() {
        takeDamage(LIFE_DRAIN_PER_TURN);
    }

    public void mend() {
        heal(MEND_HEAL_AMOUNT);
    }
}
