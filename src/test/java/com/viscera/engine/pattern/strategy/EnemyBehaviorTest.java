package com.viscera.engine.pattern.strategy;

import com.viscera.engine.model.CrawlerEnemy;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Position;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EnemyBehaviorTest {

    private static class DefaultBehavior implements EnemyBehavior {
        @Override
        public Position decideNextMove(com.viscera.engine.model.Enemy enemy, Position playerPos, GameBoard board) {
            return enemy.getPosition();
        }
    }

    @Test
    @DisplayName("Should correctly evaluate default sensory detection range contract")
    void testIsPlayerDetected() {
        DefaultBehavior behavior = new DefaultBehavior();
        CrawlerEnemy crawler = new CrawlerEnemy(new Position(5, 5)); // Detection radius = 3

        // Player at (6, 6) -> Manhattan distance = 2 (<= 3) -> Detected
        assertTrue(behavior.isPlayerDetected(crawler, new Position(6, 6)));

        // Player at (5, 8) -> Manhattan distance = 3 (<= 3) -> Detected
        assertTrue(behavior.isPlayerDetected(crawler, new Position(5, 8)));

        // Player at (5, 9) -> Manhattan distance = 4 (> 3) -> Not detected
        assertFalse(behavior.isPlayerDetected(crawler, new Position(5, 9)));

        // Safe null handling
        assertFalse(behavior.isPlayerDetected(null, new Position(0, 0)));
        assertFalse(behavior.isPlayerDetected(crawler, null));
    }
}
