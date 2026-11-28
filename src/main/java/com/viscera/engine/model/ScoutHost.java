package com.viscera.engine.model;

import java.io.Serial;

public class ScoutHost extends Host {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final int BASE_HP = 30;
    public static final int LIFE_DRAIN_PER_TURN = 1;
    public static final int MOVES_PER_DRAIN = 3;
    public static final int FLARE_COOLDOWN = 7;
    public static final float BASE_ACCURACY = 0.90f;
    public static final int BASIC_ATTACK_DAMAGE = 4;
    public static final int BASIC_ATTACK_RANGE = 3;
    public static final String DRAWBACK = "Fragile frame: Max HP 15";

    public static final String SIGNATURE_ABILITY = "Flare";
    public static final String ATTACK_ABILITY = "Piercing Shot";
    public static final int PIERCING_SHOT_COOLDOWN = 5;
    public static final int PIERCING_SHOT_DAMAGE = 10;
    public static final int PIERCING_SHOT_RANGE = 6;

    public ScoutHost(Position pos) {
        this("scout_" + System.identityHashCode(pos), pos, 0);
    }

    public ScoutHost(String id, Position pos) {
        this(id, pos, 0);
    }

    public ScoutHost(String id, Position pos, int homeSectionIndex) {
        super(id, "Scout", pos, BASE_HP, LIFE_DRAIN_PER_TURN, FLARE_COOLDOWN,
                BASE_ACCURACY, BASIC_ATTACK_DAMAGE, BASIC_ATTACK_RANGE,
                SIGNATURE_ABILITY, DRAWBACK);
        this.homeSectionIndex = homeSectionIndex;
        this.movesPerLifeDrain = MOVES_PER_DRAIN;
        setAttackAbility(ATTACK_ABILITY, PIERCING_SHOT_COOLDOWN);
    }

    @Override
    public void applyTurnDrain() {
        // Scout drains 1 life every 3 moves via onHostMove()
    }
}
