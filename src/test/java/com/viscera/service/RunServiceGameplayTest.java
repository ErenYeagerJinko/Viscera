package com.viscera.service;

import com.viscera.api.dto.CommandRequest;
import com.viscera.api.dto.CreateRunRequest;
import com.viscera.api.dto.RunResponse;
import com.viscera.api.dto.TileDto;
import com.viscera.dal.connection.ConnectionPool;
import com.viscera.dal.connection.DatabaseConfig;
import com.viscera.dal.dao.ProfileDaoJdbcImpl;
import com.viscera.dal.dao.RunDaoJdbcImpl;
import com.viscera.dal.dao.SaveGameDaoJdbcImpl;
import com.viscera.dal.migration.DatabaseMigrator;
import com.viscera.exception.LieThresholdNotMetException;
import com.viscera.exception.RunNotFoundException;
import com.viscera.exception.ValidationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Guest runs, previews, recall, eject rules and what the run view may reveal. */
class RunServiceGameplayTest {

    private static final Set<String> HAZARDS = Set.of("SPIKES", "SPIKE", "POISON_VENT", "DEEP_WATER");

    private RunServiceImpl runService;

    @BeforeEach
    void setUp() throws Exception {
        ConnectionPool.initialize(DatabaseConfig.inMemory());
        new DatabaseMigrator(ConnectionPool.getDataSource()).runMigrations();
        runService = new RunServiceImpl(new ProfileDaoJdbcImpl(ConnectionPool.getDataSource()),
                new RunDaoJdbcImpl(ConnectionPool.getDataSource()),
                new SaveGameDaoJdbcImpl(ConnectionPool.getDataSource()));
    }

    @AfterEach
    void tearDown() {
        ConnectionPool.closePool();
    }

    private RunResponse guestRun() throws Exception {
        return runService.startNewRun(new CreateRunRequest(0x5EEDL, null, "GUARD", true));
    }

    @Test
    void guestRunNeedsNoPlayerIdAndIsNotSaved() throws Exception {
        RunResponse run = guestRun();

        assertTrue(runService.hasActiveRun(run.getRunId()));
        assertDoesNotThrow(() -> runService.endRun(run.getRunId(), false));
        assertFalse(runService.hasActiveRun(run.getRunId()));
    }

    @Test
    void runStartsWithTheFirstSectionPreview() throws Exception {
        RunResponse start = guestRun();

        assertEquals(5f, start.getPreviewTimeLeft(), "first section previews for 5 seconds");
        RunResponse after = runService.getRunState(start.getRunId());
        assertEquals(0f, after.getPreviewTimeLeft(), "the preview is only sent once");
    }

    @Test
    void beliefViewNeverRevealsLiesOrBelievedHazards() throws Exception {
        RunResponse start = guestRun();
        RunResponse belief = runService.getRunState(start.getRunId());

        for (TileDto t : belief.getFloor().getTiles()) {
            if (!t.isVerified()) {
                assertTrue(t.isShimmering(), "every unverified tile shimmers: " + t);
                assertFalse(HAZARDS.contains(t.getVisualType()), "believed hazard sent as hazard: " + t);
            } else {
                assertFalse(t.isShimmering());
            }
        }
    }

    @Test
    void previewNeverShowsHazards() throws Exception {
        RunResponse start = guestRun();

        assertTrue(start.getPreviewTimeLeft() > 0);
        for (TileDto t : start.getFloor().getTiles()) {
            if (!t.isVerified()) {
                assertFalse(HAZARDS.contains(t.getVisualType()), "preview shows terrain and the exit only: " + t);
            }
        }
    }

    @Test
    void hudFieldsAreFilled() throws Exception {
        RunResponse start = guestRun();

        assertEquals(2, start.getRecallsRemaining(), "2 recalls per floor");
        assertTrue(start.getParTurns() > 0, "par comes from the floor");
        assertEquals(0, start.getLiesCaught());
    }

    @Test
    void recallShowsTheTrueMapWithoutUsingATurn() throws Exception {
        RunResponse start = guestRun();
        runService.getRunState(start.getRunId()); // clear the opening preview

        RunResponse recalled = runService.processCommand(start.getRunId(), new CommandRequest("RECALL"));

        assertEquals(2f, recalled.getPreviewTimeLeft());
        assertEquals(1, recalled.getRecallsRemaining());
        assertEquals(start.getTurnCount(), recalled.getTurnCount(), "a recall doesn't use a turn");
    }

    @Test
    void onlyTwoRecallsPerFloor() throws Exception {
        String id = guestRun().getRunId();
        runService.processCommand(id, new CommandRequest("RECALL"));
        runService.processCommand(id, new CommandRequest("RECALL"));

        ValidationException e = assertThrows(ValidationException.class,
                () -> runService.processCommand(id, new CommandRequest("RECALL")));
        assertTrue(e.getMessage().contains("No recalls left"));
    }

    @Test
    void runStartsWithHostlessParasite() throws Exception {
        RunResponse start = guestRun();

        assertNull(start.getPossessedHostId(), "Player must start as a hostless parasite");
        assertTrue(start.getVisibleEntities().stream().anyMatch(e -> e.getId().startsWith("parasite_")),
                "Parasite entity must be on the board at start");
        assertTrue(start.getVisibleEntities().stream().anyMatch(e -> e.getId().startsWith("host_")),
                "Initial host body must be spawned on the board ready for possession");
    }

    @Test
    void ejectNeedsTwoCaughtLies() throws Exception {
        RunResponse start = runService.startNewRun(new CreateRunRequest(0x5EEDL, null, "SCOUT", true));
        com.viscera.api.dto.EntityDto host = start.getVisibleEntities().stream()
                .filter(e -> e.getId().startsWith("host_")).findFirst().orElseThrow();
        com.viscera.api.dto.EntityDto parasite = start.getVisibleEntities().stream()
                .filter(e -> e.getId().startsWith("parasite_")).findFirst().orElseThrow();

        int dx = host.getX() - parasite.getX();
        int dy = host.getY() - parasite.getY();
        String dir = dx == 1 ? "RIGHT" : dx == -1 ? "LEFT" : dy == 1 ? "DOWN" : "UP";

        RunResponse afterMove = runService.processCommand(start.getRunId(), new CommandRequest("MOVE", dir));
        assertTrue(afterMove.getLiesCaught() < 2, "Expected fewer than 2 lies caught on initial possession");

        assertThrows(LieThresholdNotMetException.class, () -> runService.processCommand(start.getRunId(), new CommandRequest("EJECT")));
    }

    @Test
    void attackWithoutAnAdjacentEnemyIsRefused() throws Exception {
        String id = guestRun().getRunId();
        CommandRequest attack = new CommandRequest("ATTACK");
        attack.setTargetX(0);
        attack.setTargetY(0);

        assertThrows(ValidationException.class, () -> runService.processCommand(id, attack));
    }

    @Test
    void unknownCommandIsRefusedInsteadOfWaiting() throws Exception {
        RunResponse start = guestRun();

        assertThrows(ValidationException.class,
                () -> runService.processCommand(start.getRunId(), new CommandRequest("TELEPORT")));
        assertEquals(start.getTurnCount(), runService.getRunState(start.getRunId()).getTurnCount());
    }

    @Test
    void responseNamesTheHostTheParasiteIsIn() throws Exception {
        RunResponse start = guestRun();
        assertNull(start.getPossessedHostId(), "Before possessing, possessedHostId must be null");

        com.viscera.api.dto.EntityDto host = start.getVisibleEntities().stream()
                .filter(e -> e.getId().startsWith("host_")).findFirst().orElseThrow();
        com.viscera.api.dto.EntityDto parasite = start.getVisibleEntities().stream()
                .filter(e -> e.getId().startsWith("parasite_")).findFirst().orElseThrow();

        int dx = host.getX() - parasite.getX();
        int dy = host.getY() - parasite.getY();
        String dir = dx == 1 ? "RIGHT" : dx == -1 ? "LEFT" : dy == 1 ? "DOWN" : "UP";

        RunResponse after = runService.processCommand(start.getRunId(), new CommandRequest("MOVE", dir));
        assertTrue(after.getPossessedHostId() != null && after.getPossessedHostId().startsWith("host_"));
        assertTrue(after.getVisibleEntities().stream().anyMatch(e -> e.getId().equals(after.getPossessedHostId())));
    }

    @Test
    void endingAnUnknownRunIsNotFound() {
        assertThrows(RunNotFoundException.class, () -> runService.endRun("nope", true));
    }

    @Test
    void aChosenRelicLastsForTheRun() throws Exception {
        RunResponse start = guestRun();
        int recalls = start.getRecallsRemaining();

        RunResponse after = runService.chooseRelic(start.getRunId(), "CHRONO_ANCHOR");

        assertEquals(recalls + 1, after.getRecallsRemaining(), "Chrono Anchor adds a recall");
        RunResponse again = runService.chooseRelic(start.getRunId(), "chrono_anchor");
        assertEquals(recalls + 1, again.getRecallsRemaining(), "the same relic twice changes nothing");
        assertThrows(com.viscera.exception.ValidationException.class,
                () -> runService.chooseRelic(start.getRunId(), "NOT_A_RELIC"));
    }
}
