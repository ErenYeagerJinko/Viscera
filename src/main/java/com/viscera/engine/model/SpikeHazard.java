package com.viscera.engine.model;

import java.io.Serial;

public class SpikeHazard extends Hazard {
    @Serial
    private static final long serialVersionUID = 1L;

    public SpikeHazard(Position position) {
        this("spike_" + System.identityHashCode(position), position);
    }

    public SpikeHazard(String id, Position position) {
        super(id, "Spikes", position, 1);
    }
}


