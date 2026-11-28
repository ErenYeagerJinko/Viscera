package com.viscera.client.ui.screen;

import com.viscera.client.ui.state.RunRecords.FloorResult;
import com.viscera.client.ui.state.RunRecords.RunSummary;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The summary's heading says how the run went, not just how the last floor went. */
class RunSummaryHeadingTest {

    private static final List<FloorResult> TWO_FLOORS = List.of(
            new FloorResult(1, 0, 56, 48, 2, "Sensory Web"), new FloorResult(2, 0, 52, 52, 3, null));

    @Test
    void aRunThatDiedAfterClearingFloorsIsOver() {
        RunSummary lost = new RunSummary(1L, "Demo", TWO_FLOORS, List.of("Guard"), false,
                "Your host gave out.", "Find a spare host.", 3);
        assertEquals("Run over", RunSummaryScreen.heading(lost));
        assertEquals(3, lost.endFloor());
    }

    @Test
    void aWonRunIsAVictory() {
        assertEquals("Victory!", RunSummaryScreen.heading(new RunSummary(1L, "Demo", TWO_FLOORS, List.of(), true)));
    }

    @Test
    void aPracticeFloorThatWasClearedSaysSo() {
        RunSummary practice = new RunSummary(1L, "Guest", TWO_FLOORS.subList(0, 1), List.of("Guard"), false);
        assertEquals("Floor cleared", RunSummaryScreen.heading(practice));
        assertEquals(0, practice.endFloor(), "older summaries don't know the floor");
    }

    @Test
    void nothingClearedIsOver() {
        assertEquals("Run over", RunSummaryScreen.heading(new RunSummary(1L, "Guest", List.of(), List.of(), false)));
    }

    @Test
    void totalLiesAndScorePreservedEvenIfNoFloorCleared() {
        RunSummary summary = new RunSummary(1L, "Guest", List.of(), List.of("Guard", "Medic"), false,
                "Parasite expired without a host.", "Find a new host quickly.", 1, 3, 95L);
        assertEquals(3, summary.totalLies());
        assertEquals(95L, summary.total());
    }
}
