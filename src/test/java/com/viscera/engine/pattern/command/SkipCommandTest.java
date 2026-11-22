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

class SkipCommandTest {

    private GameBoard board;
    private Parasite parasite;
    private RunState runState;

    @BeforeEach
    void setUp() {
        Floor floor = new Floor(1, 10, 10);
        board = new GameBoard(floor);
        parasite = new Parasite(new Position(3, 3));
        board.addEntity(parasite);
        runState = new RunState(42L);
    }

    @Test
    @DisplayName("Should advance turn and apply host metabolic drain when possessed")
    void testSkipDrainsHost() {
        GuardHost host = new GuardHost(new Position(3, 3));
        parasite.possess(host);
        host.triggerCooldown();

        int hostHpBefore = host.getCurrentHp();
        int cooldownBefore = host.getCooldownRemaining();
        int turnsBefore = runState.getTurnCount();

        SkipCommand skip = new SkipCommand();
        assertEquals("SKIP", skip.getCommandName());
        assertTrue(skip.isValid(board, parasite, runState));
        assertTrue(skip.execute(board, parasite, runState));

        assertEquals(hostHpBefore - host.getLifeDrainPerTurn(), host.getCurrentHp());
        assertEquals(cooldownBefore - 1, host.getCooldownRemaining());
        assertEquals(turnsBefore + 1, runState.getTurnCount());
    }

    @Test
    @DisplayName("Should decrement hostless turns remaining when skipping without a host")
    void testSkipHostless() {
        assertTrue(parasite.isHostless());
        int remainingBefore = parasite.getHostlessTurnsRemaining();

        SkipCommand skip = new SkipCommand();
        assertTrue(skip.execute(board, parasite, runState));

        assertEquals(remainingBefore - 1, parasite.getHostlessTurnsRemaining());
    }

    @Test
    @DisplayName("Should kill parasite when hostless turns expire on skip")
    void testSkipHostlessExpiration() {
        for (int i = 0; i < 4; i++) {
            parasite.decrementHostlessTurns();
        }
        assertEquals(1, parasite.getHostlessTurnsRemaining());

        SkipCommand skip = new SkipCommand();
        skip.execute(board, parasite, runState);

        assertFalse(parasite.isAlive());
    }

    @Test
    @DisplayName("Should verify equals, hashCode, and toString contracts")
    void testEqualsAndHashCode() {
        SkipCommand cmd1 = new SkipCommand();
        SkipCommand cmd2 = new SkipCommand();

        assertEquals(cmd1, cmd2);
        assertEquals(cmd1.hashCode(), cmd2.hashCode());
        assertTrue(cmd1.toString().contains("SkipCommand"));
    }
}
