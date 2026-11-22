package com.viscera.engine.pattern.command;

import com.viscera.engine.model.CrawlerEnemy;
import com.viscera.engine.model.Direction;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.GuardHost;
import com.viscera.engine.model.Parasite;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.RunState;
import com.viscera.engine.model.SpikeHazard;
import com.viscera.engine.model.Tile;
import com.viscera.engine.model.TileType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MoveCommandTest {

    private GameBoard board;
    private Floor floor;
    private Parasite parasite;
    private RunState runState;

    @BeforeEach
    void setUp() {
        floor = new Floor(1, 10, 10);
        for (int y = 0; y < 10; y++) {
            for (int x = 0; x < 10; x++) {
                floor.setTile(x, y, new Tile(new Position(x, y), TileType.FLOOR));
            }
        }
        board = new GameBoard(floor);
        parasite = new Parasite(new Position(5, 5));
        board.addEntity(parasite);
        runState = new RunState(12345L);
    }

    @Test
    @DisplayName("Should successfully move player into valid adjacent passable tile")
    void testMoveValidDirection() {
        MoveCommand command = new MoveCommand(Direction.RIGHT);
        assertEquals("MOVE", command.getCommandName());
        assertEquals(Direction.RIGHT, command.getDirection());

        assertTrue(command.isValid(board, parasite, runState));
        assertTrue(command.execute(board, parasite, runState));

        assertEquals(new Position(6, 5), parasite.getPosition());
    }

    @Test
    @DisplayName("Should fail when attempting to move into a wall or out of bounds")
    void testMoveImpassableTile() {
        floor.setTile(5, 4, new Tile(new Position(5, 4), TileType.WALL));
        MoveCommand moveUp = new MoveCommand(Direction.UP);

        assertFalse(moveUp.isValid(board, parasite, runState));
        assertFalse(moveUp.execute(board, parasite, runState));
        assertEquals(new Position(5, 5), parasite.getPosition());

        // Out of bounds test
        parasite.setPosition(new Position(0, 0));
        MoveCommand moveLeft = new MoveCommand(Direction.LEFT);
        assertFalse(moveLeft.isValid(board, parasite, runState));
        assertFalse(moveLeft.execute(board, parasite, runState));
    }

    @Test
    @DisplayName("Should possess unpossessed host when moving into its position while hostless")
    void testMoveBumpPossession() {
        GuardHost host = new GuardHost(new Position(5, 6));
        board.addEntity(host);

        MoveCommand moveDown = new MoveCommand(Direction.DOWN);
        assertTrue(moveDown.isValid(board, parasite, runState));
        assertTrue(moveDown.execute(board, parasite, runState));

        assertFalse(parasite.isHostless());
        assertEquals(host, parasite.getCurrentHost());
        assertEquals(new Position(5, 6), parasite.getPosition());
    }

    @Test
    @DisplayName("Should attack enemy when moving into enemy position and remove if killed")
    void testMoveBumpAttackEnemy() {
        CrawlerEnemy enemy = new CrawlerEnemy(new Position(6, 5));
        enemy.takeDamage(enemy.getCurrentHp() - 4); // Leave 4 HP
        board.addEntity(enemy);

        MoveCommand moveRight = new MoveCommand(Direction.RIGHT);
        assertTrue(moveRight.isValid(board, parasite, runState));
        assertTrue(moveRight.execute(board, parasite, runState));

        assertFalse(enemy.isAlive());
        assertFalse(board.isOccupied(new Position(6, 5)));
    }

    @Test
    @DisplayName("Should trigger hazard on target tile when stepped on")
    void testMoveStepOnHazard() {
        SpikeHazard spikes = new SpikeHazard(new Position(5, 6));
        board.addEntity(spikes);

        int hpBefore = parasite.getCurrentHp();
        MoveCommand moveDown = new MoveCommand(Direction.DOWN);
        assertTrue(moveDown.execute(board, parasite, runState));

        assertEquals(new Position(5, 6), parasite.getPosition());
        assertTrue(parasite.getCurrentHp() < hpBefore);
    }

    @Test
    @DisplayName("Should verify equals, hashCode, and toString contracts")
    void testEqualsAndHashCode() {
        MoveCommand cmd1 = new MoveCommand(Direction.UP);
        MoveCommand cmd2 = new MoveCommand(Direction.UP);
        MoveCommand cmd3 = new MoveCommand(Direction.DOWN);

        assertEquals(cmd1, cmd2);
        assertNotEquals(cmd1, cmd3);
        assertEquals(cmd1.hashCode(), cmd2.hashCode());
        assertTrue(cmd1.toString().contains("UP"));
    }
}
