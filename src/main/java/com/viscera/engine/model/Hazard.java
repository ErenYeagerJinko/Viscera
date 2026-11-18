package com.viscera.engine.model;

import java.io.Serial;

public abstract class Hazard extends Entity {
    @Serial
    private static final long serialVersionUID = 1L;

    public Hazard(String id, String name, Position position, int maxHp) {
        super(id, name, position, maxHp);
    }
}


