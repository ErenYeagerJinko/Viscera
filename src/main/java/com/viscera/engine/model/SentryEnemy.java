package com.viscera.engine.model;

import java.io.Serial;

public class SentryEnemy extends Enemy {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final int BASE_HP = 14;
    public static final int BASE_POWER = 6;
    public static final int BASE_DETECTION_RADIUS = 5;
    public static final int BUDGET_COST = 40;
    public static final int BEAM_RANGE = 5;

    private Direction facingDirection;
    private boolean beamCharged;

    public SentryEnemy(Position pos) {
        this("sentry_" + System.identityHashCode(pos), pos, Direction.UP);
    }

    public SentryEnemy(String id, Position pos) {
        this(id, pos, Direction.UP);
    }

    public SentryEnemy(String id, Position pos, Direction initialFacing) {
        super(id, "Sentry", pos, BASE_HP, BASE_POWER, BASE_DETECTION_RADIUS, BUDGET_COST);
        this.facingDirection = (initialFacing != null && initialFacing != Direction.NONE)
                ? initialFacing : Direction.UP;
        this.beamCharged = false;
    }

    public Direction getFacingDirection() {
        return facingDirection;
    }

    public void setFacingDirection(Direction facingDirection) {
        if (facingDirection != null && facingDirection != Direction.NONE) {
            this.facingDirection = facingDirection;
        }
    }

    public void rotateClockwise() {
        this.facingDirection = switch (this.facingDirection) {
            case UP -> Direction.RIGHT;
            case RIGHT -> Direction.DOWN;
            case DOWN -> Direction.LEFT;
            case LEFT -> Direction.UP;
            case NONE -> Direction.UP;
        };
    }

    public boolean isBeamCharged() {
        return beamCharged;
    }

    public void setBeamCharged(boolean beamCharged) {
        this.beamCharged = beamCharged;
    }

    public int getBeamRange() {
        return BEAM_RANGE;
    }

    @Override
    public boolean canActThisTurn(int turnCount) {
        // Sentries act every turn (either charging telegraph, rotating cone, or firing beam)
        return true;
    }
}
