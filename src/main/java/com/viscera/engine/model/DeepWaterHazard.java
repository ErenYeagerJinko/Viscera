package com.viscera.engine.model;

import java.io.Serial;

public class DeepWaterHazard extends Hazard {
    @Serial
    private static final long serialVersionUID = 1L;

    public DeepWaterHazard(Position position) {
        this("deep_water_" + System.identityHashCode(position), position);
    }

    public DeepWaterHazard(String id, Position position) {
        super(id, "Deep Water", position, 1);
    }
}


