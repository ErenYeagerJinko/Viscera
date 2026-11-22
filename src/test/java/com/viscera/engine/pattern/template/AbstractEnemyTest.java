package com.viscera.engine.pattern.template;

import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.Tile;
import com.viscera.engine.model.TileType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AbstractEnemyTest {

    private GameBoard board;

    // Concrete test implementation of AbstractEnemy to test template method execution
    private static class TestEnemy extends AbstractEnemy {
        private static final long serialVersionUID = 1L;

        final List<String> lifecycleCalls = new ArrayList<>();
        boolean detectedPlayer = false;

        TestEnemy(Position pos) {
            super("test_enemy_1", "Test Enemy", pos, 20, 5, 4, 10);
        }

        @Override
        public boolean canActThisTurn(int currentTurn) {
            return true;
        }

        @Override
        protected void onTurnStart() {
            lifecycleCalls.add("onTurnStart");
        }

        @Override
        protected boolean detect(GameBoard b, Position playerPos) {
            lifecycleCalls.add("detect");
            detectedPlayer = getPosition().manhattanDistance(playerPos) <= getDetectionRadius();
            return detectedPlayer;
        }

        @Override
        protected Position decide(GameBoard b, Position playerPos) {
            lifecycleCalls.add("decide");
            return detectedPlayer ? playerPos : getPosition();
        }

        @Override
        protected void act(GameBoard b) {
            lifecycleCalls.add("act");
        }

        @Override
        protected void onTurnEnd() {
            lifecycleCalls.add("onTurnEnd");
        }
    }

    @BeforeEach
    void setUp() {
        Floor floor = new Floor(1, 10, 10);
        for (int y = 0; y < 10; y++) {
            for (int x = 0; x < 10; x++) {
                floor.setTile(x, y, new Tile(new Position(x, y), TileType.FLOOR));
            }
        }
        board = new GameBoard(floor);
    }

    @Test
    @DisplayName("Should execute template lifecycle in strict canonical order: start -> detect -> decide -> act -> end")
    void testExecuteTurnLifecycleOrder() {
        TestEnemy enemy = new TestEnemy(new Position(5, 5));
        board.addEntity(enemy);

        enemy.executeTurn(board, new Position(5, 6));

        assertEquals(
                List.of("onTurnStart", "detect", "decide", "act", "onTurnEnd"),
                enemy.lifecycleCalls
        );
        assertTrue(enemy.detectedPlayer);
    }

    @Test
    @DisplayName("Should not execute turn when enemy is dead")
    void testDeadEnemySkipsTurn() {
        TestEnemy enemy = new TestEnemy(new Position(5, 5));
        board.addEntity(enemy);
        enemy.takeDamage(enemy.getMaxHp()); // Kill enemy

        assertFalse(enemy.isAlive());
        enemy.executeTurn(board, new Position(5, 6));

        assertTrue(enemy.lifecycleCalls.isEmpty());
    }
}
