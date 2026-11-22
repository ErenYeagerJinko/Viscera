package com.viscera.engine.pattern.command;

import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.GuardHost;
import com.viscera.engine.model.Parasite;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.RunState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EjectCommandTest {

    private GameBoard board;
    private Parasite parasite;
    private GuardHost host;
    private RunState runState;

    @BeforeEach
    void setUp() {
        Floor floor = new Floor(1, 10, 10);
        board = new GameBoard(floor);
        parasite = new Parasite(new Position(2, 2));
        host = new GuardHost(new Position(2, 2));
        board.addEntity(parasite);
        board.addEntity(host);
        runState = new RunState(100L);
    }

    @Test
    @DisplayName("Should eject parasite from host and transition to hostless state")
    void testEjectSuccess() {
        parasite.possess(host);
        assertFalse(parasite.isHostless());

        EjectCommand eject = new EjectCommand();
        assertEquals("EJECT", eject.getCommandName());
        assertTrue(eject.isValid(board, parasite, runState));
        assertTrue(eject.execute(board, parasite, runState));

        assertTrue(parasite.isHostless());
        assertNull(parasite.getCurrentHost());
        assertEquals(Parasite.DEFAULT_HOSTLESS_TURNS, parasite.getHostlessTurnsRemaining());
    }

    @Test
    @DisplayName("Should fail when parasite is already hostless")
    void testEjectWhenAlreadyHostless() {
        assertTrue(parasite.isHostless());
        EjectCommand eject = new EjectCommand();

        assertFalse(eject.isValid(board, parasite, runState));
        assertFalse(eject.execute(board, parasite, runState));
    }

    @Test
    @DisplayName("Should respect enforceLieThreshold flag based on host caught lies")
    void testEjectLieThreshold() {
        parasite.possess(host);
        EjectCommand strictEject = new EjectCommand(true);

        // 0 lies caught -> not unlocked
        assertFalse(strictEject.isValid(board, parasite, runState));
        assertFalse(strictEject.execute(board, parasite, runState));

        // 1 lie caught -> still not unlocked
        host.incrementCaughtLies();
        assertFalse(strictEject.isValid(board, parasite, runState));

        // 2 lies caught -> unlocked!
        host.incrementCaughtLies();
        assertTrue(host.isEjectUnlocked());
        assertTrue(strictEject.isValid(board, parasite, runState));
        assertTrue(strictEject.execute(board, parasite, runState));
        assertTrue(parasite.isHostless());
    }

    @Test
    @DisplayName("Should verify equals, hashCode, and toString contracts")
    void testEqualsAndHashCode() {
        EjectCommand cmd1 = new EjectCommand(false);
        EjectCommand cmd2 = new EjectCommand(false);
        EjectCommand cmd3 = new EjectCommand(true);

        assertEquals(cmd1, cmd2);
        assertNotEquals(cmd1, cmd3);
        assertEquals(cmd1.hashCode(), cmd2.hashCode());
        assertTrue(cmd1.toString().contains("EjectCommand"));
    }
}
