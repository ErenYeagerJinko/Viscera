package com.viscera.engine.pattern.template;

import com.viscera.engine.model.Enemy;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Position;

import java.io.Serial;

/**
 * Template Method pattern implementation defining the algorithmic turn skeleton for enemies.
 * Every turn guarantees sequential execution of:
 * detect(board, playerPos) -> decide(board, playerPos) -> act(board).
 */
public abstract class AbstractEnemy extends Enemy {
    @Serial
    private static final long serialVersionUID = 1L;

    public AbstractEnemy(String id, String name, Position position, int maxHp,
                         int attackPower, int detectionRadius, int budgetCost) {
        super(id, name, position, maxHp, attackPower, detectionRadius, budgetCost);
    }

    /**
     * GoF Template Method defining the canonical execution lifecycle for enemy turns:
     * 1. detect: scans surroundings for player organism
     * 2. decide: computes pathfinding or telegraphed strike target
     * 3. act: executes physical movement or combat resolution
     *
     * @param board     active game board
     * @param playerPos last known player coordinate
     */
    public final void executeTurn(GameBoard board, Position playerPos) {
        if (!isAlive()) {
            return;
        }
        onTurnStart();
        detect(board, playerPos);
        decide(board, playerPos);
        act(board);
        onTurnEnd();
    }

    /**
     * Senses presence of the player organism within line-of-sight or detection radius.
     *
     * @param board     active game board
     * @param playerPos player coordinate
     * @return true if player is detected
     */
    protected abstract boolean detect(GameBoard board, Position playerPos);

    /**
     * Computes next movement coordinate, telegraphed attack zone, or ability charge.
     *
     * @param board     active game board
     * @param playerPos player coordinate
     * @return target destination or attack position
     */
    protected abstract Position decide(GameBoard board, Position playerPos);

    /**
     * Executes physical movement, melee strike, or hazard deployment.
     *
     * @param board active game board
     */
    protected abstract void act(GameBoard board);

    /**
     * Hook method executed immediately prior to turn detection.
     */
    protected void onTurnStart() {
    }

    /**
     * Hook method executed immediately following action resolution.
     */
    protected void onTurnEnd() {
    }
}
