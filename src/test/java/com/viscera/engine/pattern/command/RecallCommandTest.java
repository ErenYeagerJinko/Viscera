package com.viscera.engine.pattern.command;

import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Parasite;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.RunState;
import com.viscera.engine.model.Section;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RecallCommandTest {

    private GameBoard board;
    private Floor floor;
    private Section section;
    private Parasite parasite;
    private RunState runState;

    @BeforeEach
    void setUp() {
        floor = new Floor(1, 20, 20);
        section = new Section(0, 0, 0, 10, 10, 0.0f);
        section.setPreviewExpired(true);
        floor.addSection(section);
        board = new GameBoard(floor);

        parasite = new Parasite(new Position(3, 3));
        board.addEntity(parasite);
        runState = new RunState(999L);
    }

    @Test
    @DisplayName("Should spend 1 floor recall and reactivate 2.0s section preview")
    void testRecallExecution() {
        assertEquals(2, runState.getRecallsRemaining());
        assertTrue(section.isPreviewExpired());

        RecallCommand recall = new RecallCommand(0);
        assertEquals("RECALL", recall.getCommandName());
        assertEquals(0, recall.getTargetSectionIndex());

        assertTrue(recall.isValid(board, parasite, runState));
        assertTrue(recall.execute(board, parasite, runState));

        assertEquals(1, runState.getRecallsRemaining());
        assertFalse(section.isPreviewExpired());
        assertEquals(RecallCommand.RECALL_DURATION_SECONDS, section.getPreviewDurationSeconds());
    }

    @Test
    @DisplayName("Should fail validation and execution when floor recalls are exhausted")
    void testRecallExhausted() {
        runState.useRecall();
        runState.useRecall();
        assertEquals(0, runState.getRecallsRemaining());

        RecallCommand recall = new RecallCommand();
        assertFalse(recall.isValid(board, parasite, runState));
        assertFalse(recall.execute(board, parasite, runState));
    }

    @Test
    @DisplayName("Should verify equals, hashCode, and toString contracts")
    void testEqualsAndHashCode() {
        RecallCommand cmd1 = new RecallCommand(0);
        RecallCommand cmd2 = new RecallCommand(0);
        RecallCommand cmd3 = new RecallCommand(1);

        assertEquals(cmd1, cmd2);
        assertNotEquals(cmd1, cmd3);
        assertEquals(cmd1.hashCode(), cmd2.hashCode());
        assertTrue(cmd1.toString().contains("targetSectionIndex=0"));
    }
}
