package com.viscera.engine.pattern.command;

import com.viscera.engine.model.Direction;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Parasite;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.RunState;
import com.viscera.engine.model.Tile;
import com.viscera.engine.model.TileType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CommandHistoryTest {

    private GameBoard board;
    private Parasite parasite;
    private RunState runState;

    @BeforeEach
    void setUp() {
        Floor floor = new Floor(1, 10, 10);
        for (int y = 0; y < 10; y++) {
            for (int x = 0; x < 10; x++) {
                floor.setTile(x, y, new Tile(new Position(x, y), TileType.FLOOR));
            }
        }
        board = new GameBoard(floor);
        parasite = new Parasite(new Position(0, 0));
        board.addEntity(parasite);
        runState = new RunState(500L);
    }

    @Test
    @DisplayName("Should record commands and query chronological history")
    void testRecordAndQuery() {
        CommandHistory history = new CommandHistory();
        assertTrue(history.isEmpty());
        assertEquals(0, history.size());
        assertTrue(history.getLastCommand().isEmpty());

        MoveCommand move1 = new MoveCommand(Direction.RIGHT);
        MoveCommand move2 = new MoveCommand(Direction.DOWN);
        SkipCommand skip = new SkipCommand();

        history.record(move1);
        history.record(move2);
        history.record(skip);

        assertFalse(history.isEmpty());
        assertEquals(3, history.size());
        assertEquals(move1, history.get(0));
        assertEquals(move2, history.get(1));
        assertEquals(skip, history.get(2));
        assertEquals(skip, history.getLastCommand().orElse(null));

        List<Command> recorded = history.getRecordedCommands();
        assertEquals(3, recorded.size());
        assertThrows(UnsupportedOperationException.class, () -> recorded.add(new SkipCommand()));
    }

    @Test
    @DisplayName("Should replay recorded commands sequentially modifying board state")
    void testReplay() {
        CommandHistory history = new CommandHistory();
        history.record(new MoveCommand(Direction.RIGHT));
        history.record(new MoveCommand(Direction.RIGHT));
        history.record(new MoveCommand(Direction.DOWN));

        assertEquals(new Position(0, 0), parasite.getPosition());
        boolean success = history.replay(board, parasite, runState);

        assertTrue(success);
        assertEquals(new Position(2, 1), parasite.getPosition());
    }

    @Test
    @DisplayName("Should clear recorded commands")
    void testClear() {
        CommandHistory history = new CommandHistory();
        history.record(new SkipCommand());
        assertEquals(1, history.size());

        history.clear();
        assertEquals(0, history.size());
        assertTrue(history.isEmpty());
    }

    @Test
    @DisplayName("Should verify equals, hashCode, and toString contracts")
    void testEqualsAndHashCode() {
        CommandHistory h1 = new CommandHistory(List.of(new SkipCommand()));
        CommandHistory h2 = new CommandHistory(List.of(new SkipCommand()));
        CommandHistory h3 = new CommandHistory();

        assertEquals(h1, h2);
        assertNotEquals(h1, h3);
        assertEquals(h1.hashCode(), h2.hashCode());
        assertTrue(h1.toString().contains("recordedCommandsCount=1"));
    }
}
