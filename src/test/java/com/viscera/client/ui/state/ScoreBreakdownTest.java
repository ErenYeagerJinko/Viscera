package com.viscera.client.ui.state;

import com.viscera.client.ui.component.RelicChoiceDialog;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** How the summary explains each floor's score, the count-up, and the relic icons. */
class ScoreBreakdownTest {

    @Test
    void thePartsAddUpToTheFloorScore() {
        int[][] floors = {{24, 40, 35, 1}, {0, 30, 45, 0}, {30, 20, 20, 3}, {12, 50, 10, 2}};
        for (int[] f : floors) {
            int sum = ScoreFormula.parts(f[0], f[1], f[2], f[3]).stream().mapToInt(ScoreFormula.Part::points).sum();
            assertEquals(ScoreFormula.floorScore(f[0], f[1], f[2], f[3]), sum);
        }
    }

    @Test
    void eachPartSaysHowItWasWorkedOut() {
        List<ScoreFormula.Part> parts = ScoreFormula.parts(24, 40, 35, 1);
        assertEquals(new ScoreFormula.Part("base", "", 500), parts.get(0));
        assertEquals(new ScoreFormula.Part("life", "24 × 2", 48), parts.get(1));
        assertEquals(new ScoreFormula.Part("under par", "5 × 3", 15), parts.get(2));
        assertEquals(new ScoreFormula.Part("lies", "1 × 15", -15), parts.get(3));
    }

    @Test
    void overParAndNegativeLifeCountAsZero() {
        List<ScoreFormula.Part> parts = ScoreFormula.parts(-3, 20, 30, 0);
        assertEquals(0, parts.get(1).points());
        assertEquals(0, parts.get(2).points());
    }

    @Test
    void theTotalCountsUpAndLandsExactly() {
        assertEquals(0, ScoreFormula.countUp(2140, 0, 1.2));
        assertEquals(0, ScoreFormula.countUp(2140, -0.5, 1.2), "before it starts");
        long half = ScoreFormula.countUp(2140, 0.6, 1.2);
        assertTrue(half > 1070 && half < 2140, "eases out: past halfway at half the time");
        assertEquals(2140, ScoreFormula.countUp(2140, 1.2, 1.2));
        assertEquals(2140, ScoreFormula.countUp(2140, 5, 1.2));
        assertEquals(2140, ScoreFormula.countUp(2140, 0.1, 0), "no time: straight to the total");
        long last = -1;
        for (double t = 0; t <= 1.2; t += 0.05) {
            long now = ScoreFormula.countUp(2140, t, 1.2);
            assertTrue(now >= last, "never counts down");
            last = now;
        }
    }

    @Test
    void everyRelicHasItsOwnIcon() {
        Set<String> seen = new HashSet<>();
        for (RunRecords.Relic r : RunRecords.catalog()) {
            String path = RelicChoiceDialog.iconPath(r.id());
            assertNotNull(path, r.id());
            assertTrue(seen.add(path), "two relics share " + path);
        }
        // the items pack is shared outside git; check the files where it is installed
        assumeTrue(getClass().getResource("/items/relics/relic_1.png") != null, "art pack not installed");
        for (String path : seen) {
            assertNotNull(getClass().getResource(path), path);
        }
        for (String frame : List.of("default", "gold", "chosen")) {
            assertNotNull(getClass().getResource("/items/relic_frames/frame_" + frame + ".png"), frame);
        }
    }
}
