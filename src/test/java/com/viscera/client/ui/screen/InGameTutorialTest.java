package com.viscera.client.ui.screen;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InGameTutorialTest {

    private static InGameTutorial.Context ctx(boolean preview, boolean hostless, int life, boolean eject,
                                              boolean lie, boolean enemy, String ability, boolean ready) {
        return new InGameTutorial.Context(preview, hostless, life, eject, lie, enemy, ability, ready,
                "F", "E", "R", "Q"); // the default keys: attack, ability, recall, eject
    }

    @Test
    void numbersCountSequentiallyRegardlessOfOrder() {
        InGameTutorial tut = new InGameTutorial();

        InGameTutorial.Tip t1 = tut.update(ctx(false, false, 30, false, false, false, "Brace", true));
        assertNotNull(t1);
        assertEquals(1, t1.number());
        assertEquals(InGameTutorial.Step.FIRST_HOST, t1.step());

        InGameTutorial.Tip t2 = tut.update(ctx(false, false, 29, false, true, false, "Brace", true));
        assertNotNull(t2);
        assertEquals(2, t2.number());
        assertEquals(InGameTutorial.Step.LIE_CAUGHT, t2.step());
        assertTrue(t2.keyHint().contains("R"));
        assertTrue(t2.keyHint().contains("Q · Eject"), t2.keyHint());

        InGameTutorial.Tip t3 = tut.update(ctx(false, false, 28, false, false, true, "Brace", true));
        assertNotNull(t3);
        assertEquals(3, t3.number());
        assertEquals(InGameTutorial.Step.ENEMY_TELEGRAPH, t3.step());
        assertTrue(t3.keyHint().contains("F"));
    }

    @Test
    void teachesPreviewThenHostlessThenFirstHostInOrder() {
        InGameTutorial tut = new InGameTutorial();

        InGameTutorial.Tip preview = tut.update(ctx(true, true, 5, false, false, false, null, false));
        assertNotNull(preview);
        assertEquals(1, preview.number());
        assertEquals(InGameTutorial.Step.SECTION_PREVIEW, preview.step());

        InGameTutorial.Tip hostless = tut.update(ctx(false, true, 5, false, false, false, null, false));
        assertNotNull(hostless);
        assertEquals(2, hostless.number());
        assertEquals(InGameTutorial.Step.HOSTLESS_START, hostless.step());

        InGameTutorial.Tip firstHost = tut.update(ctx(false, false, 30, false, false, false, "Brace", true));
        assertNotNull(firstHost);
        assertEquals(3, firstHost.number());
        assertEquals(InGameTutorial.Step.FIRST_HOST, firstHost.step());
    }

    @Test
    void dismissHidesCurrentButAllowsNextMilestoneAndDisableStopsAll() {
        InGameTutorial tut = new InGameTutorial();
        tut.update(ctx(false, false, 25, false, false, false, "Brace", true));
        tut.dismissCurrent();
        assertNull(tut.update(ctx(false, false, 24, false, false, false, "Brace", true)));

        InGameTutorial.Tip swapTip = tut.update(ctx(false, false, 6, false, false, false, "Brace", true));
        assertNotNull(swapTip);
        assertEquals(InGameTutorial.Step.SWAP_HOST, swapTip.step());
        // swapping is done by walking into a host, and only a new host restores Trust
        assertTrue(swapTip.keyHint().contains("Walk into a host"), swapTip.keyHint());
        assertTrue(swapTip.body().contains("never used"), swapTip.body());

        tut.disableForRun();
        assertTrue(tut.isDisabled());
        assertNull(tut.update(ctx(false, false, 4, true, true, true, "Brace", true)));
    }

    @Test
    void autoCompletesTipsWhenPlayerPerformsTheAction() {
        InGameTutorial tut = new InGameTutorial();
        // Trigger ENEMY_TELEGRAPH
        InGameTutorial.Tip enemyTip = tut.update(ctx(false, false, 20, false, false, true, "Brace", true));
        assertNotNull(enemyTip);
        assertEquals(InGameTutorial.Step.ENEMY_TELEGRAPH, enemyTip.step());

        // Enemy defeated/out of sight -> ENEMY_TELEGRAPH clears and FIRST_HOST appears
        InGameTutorial.Tip nextTip = tut.update(ctx(false, false, 19, false, false, false, "Brace", true));
        assertNotNull(nextTip);
        assertEquals(InGameTutorial.Step.FIRST_HOST, nextTip.step());
    }
}
