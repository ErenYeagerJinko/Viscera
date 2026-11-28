package com.viscera.engine.model;

import java.io.Serial;

/**
 * Ghost Host: Spectral host.
 * Active: Phase (4-turn cooldown, 85% map knowledge) — grants 3 charges to phase through
 * walls, hazards, or evade enemy attacks.
 */
public class GhostHost extends Host {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final int BASE_HP = 32;
    public static final int LIFE_DRAIN_PER_TURN = 1;
    public static final int PHASE_COOLDOWN = 4;
    public static final int PHASE_CHARGES = 3;
    public static final float BASE_ACCURACY = 0.85f;
    public static final int BASIC_ATTACK_DAMAGE = 5;
    public static final int BASIC_ATTACK_RANGE = 1;
    public static final String DRAWBACK = "Ethereal frame: fragile without Phase active";
    public static final String SIGNATURE_ABILITY = "Phase";

    public GhostHost(Position pos) {
        this("ghost_" + System.identityHashCode(pos), pos, 0);
    }

    public GhostHost(String id, Position pos) {
        this(id, pos, 0);
    }

    public GhostHost(String id, Position pos, int homeSectionIndex) {
        super(id, "Ghost", pos, BASE_HP, LIFE_DRAIN_PER_TURN, PHASE_COOLDOWN,
                BASE_ACCURACY, BASIC_ATTACK_DAMAGE, BASIC_ATTACK_RANGE,
                SIGNATURE_ABILITY, DRAWBACK);
        this.homeSectionIndex = homeSectionIndex;
    }

    @Override
    public void applyTurnDrain() {
        takeDamage(LIFE_DRAIN_PER_TURN);
    }
}
