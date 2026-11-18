package com.viscera.engine.model;

public enum TileType {
    EMPTY(false, false, false),
    FLOOR(true, false, false),
    WALL(false, true, false),
    EXIT_DOOR(true, false, false),
    SPIKES(true, false, true),
    POISON_VENT(true, false, true),
    DEEP_WATER(true, false, true);

    private final boolean passable;
    private final boolean blocksVision;
    private final boolean hazard;

    TileType(boolean passable, boolean blocksVision, boolean hazard) {
        this.passable = passable;
        this.blocksVision = blocksVision;
        this.hazard = hazard;
    }

    public boolean isPassable() {
        return passable;
    }

    public boolean isBlocksVision() {
        return blocksVision;
    }

    public boolean isHazard() {
        return hazard;
    }
}
