package com.viscera.client.ui.state;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RunRecordsTest {

    @Test
    void scoreFormulaMatchesTheGdd() {
        assertEquals(500 + 2 * 20 + 3 * 5 - 15 * 2, ScoreFormula.floorScore(20, 30, 25, 2));
        assertEquals(500, ScoreFormula.floorScore(0, 10, 40, 0), "over par adds nothing");
        assertEquals(0, ScoreFormula.floorScore(0, 0, 0, 100), "never below zero");
    }

    @Test
    void parRoundsUpWithoutFloatingPointErrors() {
        assertEquals(14, ScoreFormula.par(10), "10 x 1.4 is exactly 14");
        assertEquals(42, ScoreFormula.par(30));
        assertEquals(2, ScoreFormula.par(1), "1.4 rounds up to 2");
        assertEquals(17, ScoreFormula.par(12), "16.8 rounds up to 17");
        assertEquals(0, ScoreFormula.par(0));
    }

    @Test
    void offerIsThreeDistinctUnownedRelicsAndRepeatable() {
        List<RunRecords.Relic> offer = RunRecords.offer(42L, 1, List.of("CHRONO_ANCHOR"));

        assertEquals(3, offer.size());
        assertEquals(3, new HashSet<>(offer).size());
        assertTrue(offer.stream().noneMatch(r -> r.id().equals("CHRONO_ANCHOR")));
        assertEquals(offer, RunRecords.offer(42L, 1, List.of("CHRONO_ANCHOR")));
    }

    @Test
    void offerShrinksWhenFewRelicsAreLeft() {
        List<String> owned = RunRecords.catalog().stream().limit(5).map(RunRecords.Relic::id).toList();

        assertEquals(1, RunRecords.offer(1L, 6, owned).size());
    }

    @Test
    void summaryTotals() {
        RunRecords.RunSummary summary = new RunRecords.RunSummary(7L, "Eren", List.of(
                new RunRecords.FloorResult(1, 20, 25, 30, 2, "Chrono Anchor"),
                new RunRecords.FloorResult(2, 10, 40, 30, 0, null)), List.of("Guard", "Medic"), false);

        assertEquals(ScoreFormula.floorScore(20, 30, 25, 2) + ScoreFormula.floorScore(10, 30, 40, 0),
                summary.total());
        assertEquals(2, summary.totalLies());
    }

    @Test
    void sampleRunsAreSortedBestFirst() {
        List<RunRecords.RunRecord> runs = RunRecords.sampleRuns();

        for (int i = 1; i < runs.size(); i++) {
            assertFalse(runs.get(i).score() > runs.get(i - 1).score());
        }
    }
}
