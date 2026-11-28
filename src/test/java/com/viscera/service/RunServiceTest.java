package com.viscera.service;

import com.viscera.api.dto.CommandRequest;
import com.viscera.api.dto.CreateRunRequest;
import com.viscera.api.dto.RunResponse;
import com.viscera.dal.connection.ConnectionPool;
import com.viscera.dal.connection.DatabaseConfig;
import com.viscera.dal.dao.ProfileDao;
import com.viscera.dal.dao.ProfileDaoJdbcImpl;
import com.viscera.dal.dao.RunDao;
import com.viscera.dal.dao.RunDaoJdbcImpl;
import com.viscera.dal.dao.SaveGameDao;
import com.viscera.dal.dao.SaveGameDaoJdbcImpl;
import com.viscera.dal.dto.PlayerDto;
import com.viscera.dal.migration.DatabaseMigrator;
import com.viscera.exception.DatabaseException;
import com.viscera.exception.RunNotFoundException;
import com.viscera.exception.ValidationException;
import com.viscera.orm.entity.GameRunEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("RunService Authoritative Simulation Tests (ANS-09)")
class RunServiceTest {

    private RunService runService;
    private ProfileDao profileDao;
    private RunDao runDao;
    private SaveGameDao saveGameDao;

    private String playerId;

    @BeforeEach
    void setUp() throws DatabaseException {
        ConnectionPool.initialize(DatabaseConfig.inMemory());
        DatabaseMigrator migrator = new DatabaseMigrator(ConnectionPool.getDataSource());
        migrator.runMigrations();

        profileDao = new ProfileDaoJdbcImpl(ConnectionPool.getDataSource());
        runDao = new RunDaoJdbcImpl(ConnectionPool.getDataSource());
        saveGameDao = new SaveGameDaoJdbcImpl(ConnectionPool.getDataSource());

        runService = new RunServiceImpl(profileDao, runDao, saveGameDao);

        playerId = UUID.randomUUID().toString();
        profileDao.insert(new PlayerDto(playerId, "ActiveRunner", Instant.now().toString()));
    }

    @AfterEach
    void tearDown() {
        ConnectionPool.closePool();
    }

    @Test
    @DisplayName("Successfully initialize a new run session with generated floor and host")
    void testStartNewRunSuccess() throws ValidationException, DatabaseException {
        CreateRunRequest req = new CreateRunRequest(123456789L, playerId, "SCOUT", false);
        RunResponse resp = runService.startNewRun(req);

        assertNotNull(resp);
        assertNotNull(resp.getRunId());
        assertTrue(runService.hasActiveRun(resp.getRunId()));
        assertEquals(1, resp.getFloorNumber());
        assertEquals(100, resp.getTrustScore());
        assertEquals(0, resp.getTurnCount());
        assertFalse(resp.isFloorComplete());
        assertFalse(resp.isGameOver());

        assertNotNull(resp.getFloor());
        assertTrue(resp.getFloor().getWidth() > 0);
        assertTrue(resp.getFloor().getHeight() > 0);
        assertFalse(resp.getFloor().getTiles().isEmpty());

        assertNotNull(resp.getVisibleEntities());
        assertFalse(resp.getVisibleEntities().isEmpty());

        assertNotNull(resp.getEventLog());
        assertFalse(resp.getEventLog().isEmpty());
    }

    @Test
    @DisplayName("Create run validation rejects invalid parameters")
    void testStartNewRunValidation() {
        assertThrows(ValidationException.class, () -> runService.startNewRun(null));
        assertThrows(ValidationException.class, () ->
                runService.startNewRun(new CreateRunRequest(1L, null, "GUARD", false)));
        assertThrows(ValidationException.class, () ->
                runService.startNewRun(new CreateRunRequest(1L, "   ", "GUARD", false)));
        assertThrows(ValidationException.class, () ->
                runService.startNewRun(new CreateRunRequest(1L, "non-existent-player", "GUARD", false)));
    }

    @Test
    @DisplayName("Process MOVE command advances turn count and updates authoritative state")
    void testProcessCommandMove() throws Exception {
        CreateRunRequest createReq = new CreateRunRequest(98765L, playerId, "GUARD", false);
        RunResponse initial = runService.startNewRun(createReq);

        boolean moved = false;
        for (String dir : List.of("UP", "DOWN", "LEFT", "RIGHT")) {
            CommandRequest moveReq = new CommandRequest("MOVE", dir);
            RunResponse afterMove = runService.processCommand(initial.getRunId(), moveReq);
            if (afterMove.getTurnCount() >= 1) {
                assertEquals(initial.getRunId(), afterMove.getRunId());
                assertTrue(afterMove.getTurnCount() >= 1);
                assertNotNull(afterMove.getEventLog());
                moved = true;
                break;
            }
        }
        assertTrue(moved, "Expected at least one cardinal direction from start tile to be passable");
    }

    @Test
    @DisplayName("Process WAIT command advances turn without moving")
    void testProcessCommandWait() throws Exception {
        CreateRunRequest createReq = new CreateRunRequest(55555L, playerId, "BAT", false);
        RunResponse initial = runService.startNewRun(createReq);

        CommandRequest waitReq = new CommandRequest("WAIT");
        RunResponse afterWait = runService.processCommand(initial.getRunId(), waitReq);

        assertNotNull(afterWait);
        assertTrue(afterWait.getTurnCount() >= 1);
    }

    @Test
    @DisplayName("Process command rejects unknown run ID or null command")
    void testProcessCommandValidation() throws ValidationException, DatabaseException {
        CreateRunRequest createReq = new CreateRunRequest(111L, playerId, "MEDIC", false);
        RunResponse resp = runService.startNewRun(createReq);

        assertThrows(RunNotFoundException.class, () ->
                runService.processCommand("invalid-run-id", new CommandRequest("SKIP")));
        assertThrows(ValidationException.class, () ->
                runService.processCommand(resp.getRunId(), null));
        assertThrows(ValidationException.class, () ->
                runService.processCommand(resp.getRunId(), new CommandRequest(null)));
        assertThrows(ValidationException.class, () ->
                runService.processCommand(resp.getRunId(), new CommandRequest("MOVE", null)));
    }

    @Test
    @DisplayName("End run atomically persists run metrics and removes active session")
    void testEndRunAtomicPersistence() throws Exception {
        CreateRunRequest createReq = new CreateRunRequest(44444L, playerId, "GUARD", false);
        RunResponse initial = runService.startNewRun(createReq);
        String runId = initial.getRunId();

        // Advance 2 turns
        runService.processCommand(runId, new CommandRequest("SKIP"));
        runService.processCommand(runId, new CommandRequest("SKIP"));

        // End run as completed
        runService.endRun(runId, true);

        // Verify session removed from active memory
        assertFalse(runService.hasActiveRun(runId));
        assertThrows(RunNotFoundException.class, () -> runService.getRunState(runId));

        // Verify run record atomically persisted in database via RunDao
        Optional<GameRunEntity> runOpt = runDao.findById(runId);
        assertTrue(runOpt.isPresent());
        GameRunEntity runEntity = runOpt.get();
        assertEquals(runId, runEntity.getRunId());
        assertTrue(runEntity.isCompleted());
    }

    @Test
    @DisplayName("Get run state retrieves current state without advancing turn")
    void testGetRunState() throws ValidationException, DatabaseException, RunNotFoundException {
        CreateRunRequest createReq = new CreateRunRequest(77777L, playerId, "SCOUT", false);
        RunResponse initial = runService.startNewRun(createReq);

        RunResponse fetched = runService.getRunState(initial.getRunId());
        assertEquals(initial.getRunId(), fetched.getRunId());
        assertEquals(initial.getTurnCount(), fetched.getTurnCount());
    }

    @Test
    @DisplayName("Process command rejects commands after game over with ValidationException")
    void testProcessCommandRejectsWhenGameOver() throws Exception {
        CreateRunRequest createReq = new CreateRunRequest(12345L, playerId, "GUARD", false);
        RunResponse initial = runService.startNewRun(createReq);
        String runId = initial.getRunId();

        // Parasite starts hostless with 5 turns to possess a host.
        // Waiting 5 turns causes parasite to expire without a host (Game Over).
        RunResponse gameOverResp = null;
        for (int i = 0; i < 5; i++) {
            gameOverResp = runService.processCommand(runId, new CommandRequest("WAIT"));
        }
        assertNotNull(gameOverResp);
        assertTrue(gameOverResp.isGameOver());

        // Subsequent commands must be immediately rejected with 400 Bad Request / ValidationException
        ValidationException ex = assertThrows(ValidationException.class, () ->
                runService.processCommand(runId, new CommandRequest("WAIT")));
        assertTrue(ex.getMessage().contains("Run has already ended"));
    }

    @Test
    @DisplayName("Hostless parasite DTO reports remaining turns (5 down to 1) each turn")
    void testHostlessTurnsCountdownInResponse() throws Exception {
        CreateRunRequest createReq = new CreateRunRequest(12345L, playerId, "GUARD", false);
        RunResponse initial = runService.startNewRun(createReq);
        String runId = initial.getRunId();

        int initialHp = initial.getVisibleEntities().stream()
                .filter(e -> e.getId().startsWith("parasite_"))
                .findFirst()
                .orElseThrow()
                .getHp();
        assertEquals(5, initialHp);

        for (int expected = 4; expected >= 1; expected--) {
            RunResponse resp = runService.processCommand(runId, new CommandRequest("WAIT"));
            assertFalse(resp.isGameOver());
            int hp = resp.getVisibleEntities().stream()
                    .filter(e -> e.getId().startsWith("parasite_"))
                    .findFirst()
                    .orElseThrow()
                    .getHp();
            assertEquals(expected, hp, "Hostless turns remaining should update each turn");
        }

        RunResponse expired = runService.processCommand(runId, new CommandRequest("WAIT"));
        assertTrue(expired.isGameOver());
    }
}
