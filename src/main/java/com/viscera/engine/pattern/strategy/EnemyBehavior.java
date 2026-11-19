package com.viscera.engine.pattern.strategy;

import com.viscera.engine.model.Enemy;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Position;

import java.io.Serializable;

/**
 * Strategy pattern interface for polymorphic enemy AI decision making.
 * Defines how an enemy perceives the game board, tracks the player,
 * and selects its next move, attack tile, or ability activation.
 */
public interface EnemyBehavior extends Serializable {

    /**
     * Decides the enemy's next target coordinate or attack location.
     *
     * @param enemy     the enemy entity executing behavior
     * @param playerPos the current position of the player (host or parasite)
     * @param board     the active game board containing terrain and obstacles
     * @return the decided next position, attack target, or current position if stationary
     */
    Position decideNextMove(Enemy enemy, Position playerPos, GameBoard board);

    /**
     * Checks if the player lies within the enemy's sensory detection radius.
     *
     * @param enemy     evaluating enemy
     * @param playerPos player position
     * @return true if detected within radius
     */
    default boolean isPlayerDetected(Enemy enemy, Position playerPos) {
        if (enemy == null || playerPos == null || enemy.getPosition() == null) {
            return false;
        }
        return enemy.getPosition().manhattanDistance(playerPos) <= enemy.getDetectionRadius();
    }
}
