package com.viscera.engine.model;

import java.io.Serial;

public class PoisonGasVentHazard extends Hazard {
    @Serial
    private static final long serialVersionUID = 1L;

    public PoisonGasVentHazard(Position position) {
        this("poison_vent_" + System.identityHashCode(position), position);
    }

    public PoisonGasVentHazard(String id, Position position) {
        super(id, "Poison Gas Vent", position, 1);
    }
}


