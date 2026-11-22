package com.viscera.engine.pattern.command;

import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.GuardHost;
import com.viscera.engine.model.MedicHost;
import com.viscera.engine.model.Parasite;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.RunState;
import com.viscera.engine.pattern.strategy.BraceAbility;
import com.viscera.engine.pattern.strategy.MendAbility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UseAbilityCommandTest {

    private GameBoard board;
    private Parasite parasite;
    private GuardHost guard;
    private RunState runState;

    @BeforeEach
    void setUp() {
        Floor floor = new Floor(1, 10, 10);
        board = new GameBoard(floor);
        parasite = new Parasite(new Position(1, 1));
        guard = new GuardHost(new Position(1, 1));
        board.addEntity(parasite);
        board.addEntity(guard);
        runState = new RunState(777L);
    }

    @Test
    @DisplayName("Should auto-resolve host signature ability and put it on cooldown")
    void testAutoResolveAbility() {
        parasite.possess(guard);
        assertTrue(guard.isAbilityReady());

        UseAbilityCommand command = new UseAbilityCommand();
        assertEquals("ABILITY", command.getCommandName());
        assertTrue(command.isValid(board, parasite, runState));
        assertTrue(command.execute(board, parasite, runState));

        // Guard's Brace cooldown is triggered
        assertFalse(guard.isAbilityReady());
        assertEquals(GuardHost.BRACE_COOLDOWN, guard.getCooldownRemaining());
    }

    @Test
    @DisplayName("Should execute explicitly injected HostAbility strategy")
    void testExplicitAbility() {
        MedicHost medic = new MedicHost(new Position(1, 1));
        board.addEntity(medic);
        parasite.possess(medic);
        medic.takeDamage(10);
        int hpBefore = medic.getCurrentHp();

        MendAbility mend = new MendAbility();
        UseAbilityCommand command = new UseAbilityCommand(mend);

        assertEquals(mend, command.getAbility());
        assertTrue(command.isValid(board, parasite, runState));
        assertTrue(command.execute(board, parasite, runState));

        assertEquals(hpBefore + MendAbility.HEAL_AMOUNT, medic.getCurrentHp());
        assertEquals(MedicHost.MEND_COOLDOWN, medic.getCooldownRemaining());
    }

    @Test
    @DisplayName("Should fail when host ability is on cooldown or parasite is hostless")
    void testAbilityValidationFailure() {
        // Case 1: Hostless
        UseAbilityCommand command = new UseAbilityCommand();
        assertFalse(command.isValid(board, parasite, runState));
        assertFalse(command.execute(board, parasite, runState));

        // Case 2: On Cooldown
        parasite.possess(guard);
        guard.triggerCooldown();
        assertFalse(command.isValid(board, parasite, runState));
        assertFalse(command.execute(board, parasite, runState));
    }

    @Test
    @DisplayName("Should verify equals, hashCode, and toString contracts")
    void testEqualsAndHashCode() {
        BraceAbility brace = new BraceAbility();
        UseAbilityCommand cmd1 = new UseAbilityCommand(brace);
        UseAbilityCommand cmd2 = new UseAbilityCommand(brace);
        UseAbilityCommand cmdAuto = new UseAbilityCommand();

        assertEquals(cmd1, cmd2);
        assertNotEquals(cmd1, cmdAuto);
        assertEquals(cmd1.hashCode(), cmd2.hashCode());
        assertTrue(cmd1.toString().contains("Brace"));
    }
}
