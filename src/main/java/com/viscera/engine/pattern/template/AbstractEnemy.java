package com.viscera.engine.pattern.template;

import com.viscera.engine.model.Enemy;
import com.viscera.engine.model.Position;

import java.io.Serial;

public abstract class AbstractEnemy extends Enemy {
    @Serial
    private static final long serialVersionUID = 1L;

    public AbstractEnemy(String id, String name, Position position, int maxHp,
                         int attackPower, int detectionRadius, int budgetCost) {
        super(id, name, position, maxHp, attackPower, detectionRadius, budgetCost);
    }
}


