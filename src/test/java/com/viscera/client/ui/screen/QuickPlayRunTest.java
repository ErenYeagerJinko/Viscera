package com.viscera.client.ui.screen;

import com.viscera.client.ui.input.GameAction;
import com.viscera.client.ui.input.PlayerIntent;
import com.viscera.client.ui.render.GameArt;
import com.viscera.client.ui.render.TopDownRenderer.Cell;
import com.viscera.client.ui.render.TopDownRenderer.Terrain;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuickPlayRunTest {

    private static final PlayerIntent UP = PlayerIntent.of(GameAction.MOVE_UP);
    private static final PlayerIntent DOWN = PlayerIntent.of(GameAction.MOVE_DOWN);
    private static final PlayerIntent LEFT = PlayerIntent.of(GameAction.MOVE_LEFT);
    private static final PlayerIntent RIGHT = PlayerIntent.of(GameAction.MOVE_RIGHT);
    private static final PlayerIntent SKIP = PlayerIntent.of(GameAction.SKIP);
    private static final PlayerIntent EJECT = PlayerIntent.of(GameAction.EJECT);
    private static final PlayerIntent RECALL = PlayerIntent.of(GameAction.RECALL);

    // first lie is two tiles above the start, second is at (21, 13)
    private static final int LIE1_X = 16;
    private static final int LIE1_Y = 9;
    private static final int LIE2_X = 21;
    private static final int LIE2_Y = 13;

    private static Cell cellAt(Iterable<Cell> cells, int x, int y) {
        for (Cell c : cells) {
            if (c.x() == x && c.y() == y) {
                return c;
            }
        }
        throw new AssertionError("no cell at " + x + "," + y);
    }

    private static QuickPlayRun withoutCrawler() {
        QuickPlayRun run = new QuickPlayRun();
        run.removeCrawler();
        run.possessHostForTest(QuickPlayRun.Host.GUARD);
        return run;
    }

    private static QuickPlayRun withCrawler() {
        QuickPlayRun run = new QuickPlayRun();
        run.possessHostForTest(QuickPlayRun.Host.GUARD);
        return run;
    }

    private static void catchBothLies(QuickPlayRun run) {
        run.place(LIE1_X, LIE1_Y + 1);
        run.apply(UP);
        run.place(LIE2_X - 1, LIE2_Y);
        run.apply(RIGHT);
    }

    @Test
    void startsAsParasiteHostless() {
        QuickPlayRun run = new QuickPlayRun();

        assertEquals("Parasite (hostless)", run.hostName());
        assertTrue(run.hostless());
        assertEquals(8, run.life());
        assertEquals(100, run.trust());
        assertEquals(0, run.turn());
        assertEquals(2, run.recalls());
        assertTrue(run.par() > 0);

        // Possess Guard on adjacent tile (60 HP minus 1 turn drain = 59)
        QuickPlayRun.Outcome outcome = run.apply(RIGHT);
        assertTrue(outcome.turnTaken());
        assertEquals("Guard", run.hostName());
        assertFalse(run.hostless());
        assertEquals(59, run.life());
    }

    @Test
    void liesAndBelievedHazardsAreNotShownAsTheTruth() {
        QuickPlayRun run = new QuickPlayRun();

        Cell lie = cellAt(run.beliefCells(), LIE1_X, LIE1_Y);
        Cell hazard = cellAt(run.beliefCells(), 21, 12);

        assertEquals(Terrain.FLOOR, lie.terrain());
        assertTrue(lie.believed());
        assertEquals(Terrain.CAUTION, hazard.terrain());
        for (Cell c : run.beliefCells()) {
            if (c.believed()) {
                assertFalse(c.terrain() == Terrain.SPIKES || c.terrain() == Terrain.POISON_VENT
                        || c.terrain() == Terrain.DEEP_WATER, "believed hazard drawn as hazard at " + c);
            }
        }
    }

    @Test
    void walkingIntoALieCatchesIt() {
        QuickPlayRun run = withoutCrawler();
        run.apply(UP);

        QuickPlayRun.Outcome outcome = run.apply(UP);

        assertTrue(outcome.lieCaught());
        assertTrue(outcome.turnTaken());
        assertTrue(outcome.terrainChanged());
        assertEquals(90, run.trust());
        assertEquals(1, run.lies());
        assertEquals(LIE1_Y + 1, run.playerY(), "the player doesn't move into the wall");
        Cell wall = cellAt(run.beliefCells(), LIE1_X, LIE1_Y);
        assertEquals(Terrain.WALL, wall.terrain());
        assertFalse(wall.believed());
    }

    @Test
    void knownWallDoesNotUseATurn() {
        QuickPlayRun run = withoutCrawler();
        run.place(LIE1_X, LIE1_Y + 1);
        run.apply(UP);

        QuickPlayRun.Outcome again = run.apply(UP);

        assertFalse(again.turnTaken());
        assertFalse(again.lieCaught());
        assertEquals(1, run.lies());
    }

    @Test
    void moveDrainsHostLife() {
        QuickPlayRun run = withoutCrawler();

        run.apply(LEFT);

        assertEquals(1, run.turn());
        assertEquals(59, run.life());
    }

    @Test
    void steppingOnABelievedHazardRevealsAndHurts() {
        QuickPlayRun run = withoutCrawler();
        run.place(20, 12);

        QuickPlayRun.Outcome outcome = run.apply(RIGHT);

        assertTrue(outcome.playerHit());
        assertTrue(outcome.terrainChanged());
        assertEquals(60 - 3 - 1, run.life());
        assertEquals(Terrain.SPIKES, cellAt(run.beliefCells(), 21, 12).terrain());
    }

    @Test
    void ejectNeedsTwoLies() {
        QuickPlayRun run = withoutCrawler();

        QuickPlayRun.Outcome locked = run.apply(EJECT);
        assertFalse(locked.turnTaken());
        assertFalse(run.ejectUnlocked());

        catchBothLies(run);
        assertTrue(run.ejectUnlocked());
        run.apply(EJECT);

        assertTrue(run.hostless());
        assertEquals(8, run.life(), "eight hostless turns left");
    }

    @Test
    void hostlessRunsOutAfterEightTurns() {
        QuickPlayRun run = withoutCrawler();
        catchBothLies(run);
        run.apply(EJECT);

        for (int i = 0; i < 7; i++) {
            run.apply(SKIP);
            assertFalse(run.gameOver(), "still alive after " + (i + 1) + " skips");
        }
        run.apply(SKIP);

        assertTrue(run.gameOver());
    }

    @Test
    void movingIntoTheMedicWhileHostlessPossessesIt() {
        QuickPlayRun run = withoutCrawler();
        catchBothLies(run);
        run.apply(EJECT);
        int trustBefore = run.trust();
        run.place(QuickPlayFixture.MEDIC_X + 1, QuickPlayFixture.MEDIC_Y);

        run.apply(LEFT);

        assertEquals("Medic", run.hostName());
        assertEquals(Math.min(100, trustBefore + 20), run.trust());
        assertEquals(0, run.lies());
        assertTrue(run.actors().stream().noneMatch(a -> !a.isPlayer() && a.art() == GameArt.MEDIC));
    }

    @Test
    void walkingIntoMedicWhilePossessingTransformsIntoMedic() {
        QuickPlayRun run = withoutCrawler();
        run.place(QuickPlayFixture.MEDIC_X + 1, QuickPlayFixture.MEDIC_Y);

        QuickPlayRun.Outcome outcome = run.apply(LEFT);

        assertTrue(outcome.turnTaken());
        assertEquals("Medic", run.hostName());
        assertEquals(QuickPlayRun.Host.MEDIC.maxHp - QuickPlayRun.Host.MEDIC.drain, run.life());
    }

    @Test
    void sameHostJumpingResetsStatsLikeHealth() {
        QuickPlayRun run = withoutCrawler();
        run.place(QuickPlayFixture.MEDIC_X + 1, QuickPlayFixture.MEDIC_Y);
        run.apply(LEFT); // transforms into Medic
        assertEquals("Medic", run.hostName());

        run.apply(UP); // drains Medic HP
        assertTrue(run.life() < QuickPlayRun.Host.MEDIC.maxHp);

        // Jump into another Medic
        run.possessMedic(run.playerX(), run.playerY());
        assertEquals(QuickPlayRun.Host.MEDIC.maxHp - 1, run.life());
    }

    @Test
    void crawlerTelegraphsThenBitesIfYouStay() {
        QuickPlayRun run = withCrawler();
        run.place(QuickPlayFixture.CRAWLER_X - 1, QuickPlayFixture.CRAWLER_Y);

        QuickPlayRun.ActorState crawler = run.actors().get(1);
        assertEquals(run.playerX(), crawler.targetX(), "the Crawler shows which tile it will hit");

        QuickPlayRun.Outcome outcome = run.apply(SKIP);

        assertTrue(outcome.playerHit());
        assertEquals(60 - 1 - 2, run.life());
    }

    @Test
    void steppingAwayDodgesTheTelegraphedBite() {
        QuickPlayRun run = withCrawler();
        run.place(QuickPlayFixture.CRAWLER_X - 1, QuickPlayFixture.CRAWLER_Y);

        QuickPlayRun.Outcome outcome = run.apply(UP);

        assertFalse(outcome.playerHit());
        assertEquals(59, run.life());
    }

    @Test
    void twoAttacksDestroyTheCrawler() {
        QuickPlayRun run = withCrawler();
        run.place(QuickPlayFixture.CRAWLER_X - 1, QuickPlayFixture.CRAWLER_Y);
        PlayerIntent attack = PlayerIntent.attack(QuickPlayFixture.CRAWLER_X, QuickPlayFixture.CRAWLER_Y);

        assertTrue(run.apply(attack).crawlerHit());
        run.apply(attack);
        run.apply(attack);
        run.apply(attack);

        assertEquals(0, run.crawlerHp());
        assertTrue(run.actors().stream().noneMatch(a -> a.art() == GameArt.CRAWLER), "dead Crawler isn't drawn");
    }

    @Test
    void abilityGoesOnCooldown() {
        QuickPlayRun run = withoutCrawler();

        assertEquals("SHOCKWAVE", run.inputContext().abilityId());
        assertTrue(run.apply(PlayerIntent.ability("SHOCKWAVE", null)).turnTaken());

        assertEquals(5, run.cooldown());
        assertEquals(null, run.inputContext().abilityId(), "no ability while cooling down");
        assertFalse(run.apply(PlayerIntent.ability("SHOCKWAVE", null)).turnTaken());

        for (int i = 0; i < 5; i++) {
            run.apply(SKIP);
        }
        assertEquals(0, run.cooldown());
    }

    @Test
    void recallShowsTheTruthWithoutUsingATurn() {
        QuickPlayRun run = withoutCrawler();

        QuickPlayRun.Outcome outcome = run.apply(RECALL);

        assertTrue(outcome.recall());
        assertFalse(outcome.turnTaken());
        assertEquals(1, run.recalls());
        assertEquals(Terrain.WALL, cellAt(run.trueCells(), LIE1_X, LIE1_Y).terrain());
        assertEquals(Terrain.CAUTION, cellAt(run.trueCells(), 21, 12).terrain(), "hazards stay hidden");

        run.apply(RECALL);
        assertFalse(run.apply(RECALL).recall(), "only two recalls per floor");
    }

    @Test
    void reachingTheExitClearsTheFloor() {
        QuickPlayRun run = withoutCrawler();
        run.place(25, 12);

        QuickPlayRun.Outcome outcome = run.apply(RIGHT);

        assertTrue(run.floorComplete());
        int summaryScore = com.viscera.client.ui.state.ScoreFormula.floorScore(run.hostLifeLeft(), run.par(),
                run.turn(), run.floorLies());
        assertTrue(outcome.messages().contains("Floor cleared! Score " + summaryScore + "."),
                "the log shows the same score as the run summary: " + outcome.messages());
        assertFalse(run.apply(SKIP).turnTaken(), "nothing happens after the floor is done");
    }

    @Test
    void moveTweenStartsFromThePreviousTile() {
        QuickPlayRun run = withoutCrawler();

        run.apply(LEFT);
        QuickPlayRun.ActorState player = run.actors().get(0);

        assertTrue(player.moved());
        assertEquals(QuickPlayFixture.GUARD_X, player.fromX());
    }
}
