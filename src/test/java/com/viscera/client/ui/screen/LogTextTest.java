package com.viscera.client.ui.screen;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The message log speaks to the player, not to a developer. */
class LogTextTest {

    @Test
    void plainStepsAreLeftOut() {
        assertNull(LogText.friendly("Moved to (13, 6)."));
        assertEquals(List.of("You wait."), LogText.friendly(List.of("Moved to (1, 2).", "Player waited a turn.")));
    }

    @Test
    void theStartTellsThePlayerWhatToDo() {
        assertEquals("Floor 1 begins.", LogText.friendly("Run initiated. Floor 1 generated from seed 24301."));
        assertEquals("You crawl out beside a Guard. Step into it to take it over.",
                LogText.friendly("Parasite emerged at (11, 6). Approach and possess the GUARD host at (12, 6)!"));
        assertEquals("Section 2 of 4. Memorise the layout while it's shown.",
                LogText.friendly("Section 2 of 4: memorise the layout."));
    }

    @Test
    void fightsAndBodiesReadNaturally() {
        assertEquals("You hit the Crawler for 6.", LogText.friendly("Attacked Crawler for 6 damage."));
        assertEquals("You hit the Crawler for 6. It dies.",
                LogText.friendly("Attacked Crawler for 6 damage. Crawler was defeated!"));
        assertEquals("You take over the Guard.", LogText.friendly("Possessed Guard."));
        assertEquals("You leap into the Scout.", LogText.friendly("Transformed into Scout!"));
        assertEquals("You descend to floor 2.", LogText.friendly("Descended to Floor 2."));
    }

    @Test
    void wallsAndEdgesNeverShowCoordinates() {
        assertEquals(LogText.WALL, LogText.friendly("Target tile is impassable wall: (14, 8)"));
        assertEquals("You can't go further that way.", LogText.friendly("Target position out of bounds: (40, 2)"));
        String other = LogText.friendly("Something odd happened at (3, 4).");
        assertFalse(other.contains("("), other);
    }

    @Test
    void unknownLinesPassThrough() {
        assertEquals("You recall the true layout of this section.",
                LogText.friendly("You recall the true layout of this section."));
        assertNull(LogText.friendly("  "));
    }

    @Test
    void theEndingSaysWhatHappenedAndWhatToTry() {
        assertEquals(LogText.Ending.NO_HOST, LogText.ending(List.of("Moved to (1, 1).", "Parasite expired without a host.")));
        assertEquals(LogText.Ending.KILLED, LogText.ending(List.of("Parasite perished. Game over.")));
        assertEquals(LogText.Ending.OTHER, LogText.ending(List.of("Moved to (1, 1).")));
        for (LogText.Ending e : LogText.Ending.values()) {
            assertFalse(e.cause().isBlank());
            assertFalse(e.tip().isBlank());
        }
    }

    @Test
    void aBumpPushesOutAndComesStraightBack() {
        assertEquals(0, GamePlayScreen.nudgeOffset(-0.01));
        assertEquals(0, GamePlayScreen.nudgeOffset(GamePlayScreen.NUDGE_SECONDS));
        assertEquals(GamePlayScreen.NUDGE_PIXELS, GamePlayScreen.nudgeOffset(GamePlayScreen.NUDGE_SECONDS / 2), 1e-9);
        assertTrue(GamePlayScreen.nudgeOffset(GamePlayScreen.NUDGE_SECONDS * 0.9) < GamePlayScreen.NUDGE_PIXELS / 2);
    }

    @Test
    void aRebellionReadsAsOneClearSentence() {
        assertEquals("Your host has lost all trust in you and throws you out!",
                LogText.friendly("Moved to (3, 1). Your host no longer trusts you and casts you out!"));
        assertEquals("You leap into the Scout. Your host has lost all trust in you and throws you out!",
                LogText.friendly("Transformed into Scout! Your host no longer trusts you and casts you out!"));
        assertEquals("The Guard was too weak to take you and collapses.",
                LogText.friendly("The Guard was too weak to take you and collapses."));
    }
}
