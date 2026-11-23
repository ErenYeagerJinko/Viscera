package com.viscera.integration;

import com.viscera.api.dto.CommandRequest;
import com.viscera.api.dto.ContentUpdateDto;
import com.viscera.api.dto.CreateRunRequest;
import com.viscera.api.dto.LeaderboardEntryDto;
import com.viscera.api.dto.ProfileDto;
import com.viscera.api.dto.RunResponse;
import com.viscera.api.dto.SettingsDto;
import com.viscera.dal.connection.ConnectionPool;
import com.viscera.dal.connection.DatabaseConfig;
import com.viscera.dal.dao.AdminDao;
import com.viscera.dal.dao.AdminDaoJdbcImpl;
import com.viscera.dal.dao.ContentDao;
import com.viscera.dal.dao.ContentDaoJdbcImpl;
import com.viscera.dal.dao.ProfileDao;
import com.viscera.dal.dao.ProfileDaoJdbcImpl;
import com.viscera.dal.dao.RunDao;
import com.viscera.dal.dao.RunDaoJdbcImpl;
import com.viscera.dal.dao.SaveGameDao;
import com.viscera.dal.dao.SaveGameDaoJdbcImpl;
import com.viscera.dal.migration.DatabaseMigrator;
import com.viscera.engine.belief.BeliefMap;
import com.viscera.engine.generation.SeededRandom;
import com.viscera.engine.model.GuardHost;
import com.viscera.engine.model.Parasite;
import com.viscera.engine.model.Position;
import com.viscera.exception.AbilityCooldownException;
import com.viscera.exception.AuthenticationException;
import com.viscera.exception.DatabaseException;
import com.viscera.exception.LieThresholdNotMetException;
import com.viscera.exception.ProfileNotFoundException;
import com.viscera.exception.ResourceNotFoundException;
import com.viscera.exception.RunNotFoundException;
import com.viscera.exception.SnapshotCorruptedException;
import com.viscera.exception.SnapshotException;
import com.viscera.exception.ValidationException;
import com.viscera.orm.config.HibernateUtil;
import com.viscera.orm.entity.ContentDefinitionEntity;
import com.viscera.service.AdminAuthService;
import com.viscera.service.AdminAuthServiceImpl;
import com.viscera.service.AdminService;
import com.viscera.service.AdminServiceImpl;
import com.viscera.service.ContentService;
import com.viscera.service.ContentServiceImpl;
import com.viscera.service.LeaderboardService;
import com.viscera.service.LeaderboardServiceImpl;
import com.viscera.service.ProfileService;
import com.viscera.service.ProfileServiceImpl;
import com.viscera.service.RunService;
import com.viscera.service.RunServiceImpl;
import com.viscera.service.SaveGameService;
import com.viscera.service.SaveGameServiceImpl;
import com.viscera.service.SnapshotService;
import com.viscera.service.SnapshotServiceImpl;
import com.viscera.snapshot.RunSnapshot;
import com.viscera.snapshot.SnapshotFilter;
import com.viscera.snapshot.SnapshotSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * End-to-end full system integration test suite verifying the complete backend lifecycle
 * across persistence, security, turn simulation, and administrative management.
 *
 * <p>Validates:
 * <ul>
 *     <li>Complete roguelike gameplay lifecycle (profile creation, run start, turn simulation,
 *         secure snapshot save/load, run ending, atomic archiving, leaderboard ranking, and auto-cleanup).</li>
 *     <li>Administrative balance configuration, salted credential authentication, and score purging.</li>
 *     <li>Snapshot security filtering, integrity checksum verification, and anti-tampering enforcement.</li>
 *     <li>Boundary conditions and domain exception translation.</li>
 * </ul>
 * </p>
 */
@DisplayName("End-to-End Full System Integration Tests (ANS-10)")
class EndToEndSystemIntegrationTest {

    private Path tempDbPath;

    private ProfileDao profileDao;
    private RunDao runDao;
    private SaveGameDao saveGameDao;
    private ContentDao contentDao;
    private AdminDao adminDao;

    private ProfileService profileService;
    private ContentService contentService;
    private AdminAuthService adminAuthService;
    private AdminService adminService;
    private SaveGameService saveGameService;
    private SnapshotService snapshotService;
    private SnapshotSerializer snapshotSerializer;
    private RunService runService;
    private LeaderboardService leaderboardService;

    @BeforeEach
    void setUp() throws IOException, DatabaseException {
        // Create an isolated temporary SQLite database
        tempDbPath = Files.createTempFile("viscera_e2e_", ".db");
        String dbUrl = "jdbc:sqlite:" + tempDbPath.toAbsolutePath();

        DatabaseConfig config = new DatabaseConfig(dbUrl, 10, 5000L, 5000);
        ConnectionPool.initialize(config);

        // Execute schema and seed data migrations
        DatabaseMigrator migrator = new DatabaseMigrator(ConnectionPool.getDataSource());
        migrator.runMigrations();

        // Initialize Hibernate session factory
        HibernateUtil.getSessionFactory(ConnectionPool.getDataSource());

        // Wire real DAO layer implementations
        profileDao = new ProfileDaoJdbcImpl();
        runDao = new RunDaoJdbcImpl();
        saveGameDao = new SaveGameDaoJdbcImpl();
        contentDao = new ContentDaoJdbcImpl();
        adminDao = new AdminDaoJdbcImpl();

        // Wire business services
        profileService = new ProfileServiceImpl(profileDao);
        contentService = new ContentServiceImpl(contentDao);
        adminAuthService = new AdminAuthServiceImpl(adminDao);
        adminService = new AdminServiceImpl(adminAuthService, contentService);
        saveGameService = new SaveGameServiceImpl(saveGameDao);
        snapshotService = new SnapshotServiceImpl(saveGameService);
        snapshotSerializer = new SnapshotSerializer(new SnapshotFilter());
        runService = new RunServiceImpl(profileDao, runDao, saveGameDao);
        leaderboardService = new LeaderboardServiceImpl(runDao);
    }

    @AfterEach
    void tearDown() {
        HibernateUtil.shutdown();
        ConnectionPool.closePool();

        if (tempDbPath != null) {
            try {
                Files.deleteIfExists(tempDbPath);
                Files.deleteIfExists(Path.of(tempDbPath.toString() + "-wal"));
                Files.deleteIfExists(Path.of(tempDbPath.toString() + "-shm"));
            } catch (IOException ignored) {
                // Temporary files are marked for system cleanup
            }
        }
    }

    @Test
    @DisplayName("Complete roguelike lifecycle: create profile -> tune settings -> play run -> save/load snapshot -> complete -> rank on leaderboard -> auto-cleanup")
    void testCompleteRoguelikeLifecycleFromCreationToLeaderboard()
            throws ValidationException, DatabaseException, SnapshotException,
            ProfileNotFoundException, RunNotFoundException,
            AbilityCooldownException, LieThresholdNotMetException {

        // 1. Profile Creation
        String username = "Vessel_Commander";
        ProfileDto profile = profileService.createProfile(username);
        assertNotNull(profile);
        String playerId = profile.getPlayerId();
        assertEquals(username, profile.getUsername());

        // 2. Preferences Configuration
        SettingsDto settingsDto = new SettingsDto(85, "{\"KEY_UP\":\"W\"}", true, false);
        profileService.updateSettings(playerId, settingsDto);

        ProfileDto updatedProfile = profileService.getProfile(playerId);
        assertEquals(85, updatedProfile.getVolume());
        assertTrue(updatedProfile.isColorblindMode());
        assertFalse(updatedProfile.isReducedMotion());

        // 3. Start New Game Run Session
        long seed = 777666555L;
        CreateRunRequest startReq = new CreateRunRequest(seed, playerId, "GUARD", false);
        RunResponse initialResponse = runService.startNewRun(startReq);

        assertNotNull(initialResponse);
        String runId = initialResponse.getRunId();
        assertEquals(1, initialResponse.getFloorNumber());
        assertNotNull(initialResponse.getFloor());
        assertNotNull(initialResponse.getFloor().getTiles());
        assertFalse(initialResponse.getFloor().getTiles().isEmpty());
        assertNotNull(initialResponse.getVisibleEntities());
        assertFalse(initialResponse.getVisibleEntities().isEmpty());
        assertTrue(runService.hasActiveRun(runId));

        // 4. Advance Simulation Turns (Command Processing)
        CommandRequest skipCommand = new CommandRequest("SKIP");
        RunResponse turnResponse = runService.processCommand(runId, skipCommand);
        assertNotNull(turnResponse);
        assertEquals(1, turnResponse.getTurnCount());

        // 5. Save Game State via Secure Binary Serialization
        Parasite parasite = new Parasite("p_e2e_01", new Position(2, 3));
        GuardHost host = new GuardHost("host_guard_01", new Position(2, 3));
        BeliefMap beliefMap = new BeliefMap();
        SeededRandom random = new SeededRandom(seed);

        RunSnapshot activeSnapshot = new RunSnapshot(
                1, seed, 1, 1, 1, 100,
                parasite, host, beliefMap, List.of(), List.of(), random
        );

        byte[] serializedSnapshot = snapshotSerializer.serialize(activeSnapshot);
        assertNotNull(serializedSnapshot);
        assertTrue(serializedSnapshot.length > 0);

        saveGameService.saveGame(playerId, serializedSnapshot, 1);
        assertTrue(saveGameService.hasActiveSave(playerId), "Save slot should exist for player");

        // 6. Resume / Load Game Snapshot and Verify Filter & Deserialization
        Optional<byte[]> loadedBytesOpt = saveGameService.loadGame(playerId);
        assertTrue(loadedBytesOpt.isPresent(), "Loaded snapshot bytes must be present");

        RunSnapshot restoredSnapshot = snapshotSerializer.deserialize(loadedBytesOpt.get(), RunSnapshot.class);
        assertNotNull(restoredSnapshot);
        assertEquals(seed, restoredSnapshot.getSeed());
        assertEquals(1, restoredSnapshot.getFloorIndex());
        assertEquals(1, restoredSnapshot.getTurnCount());
        assertEquals("p_e2e_01", restoredSnapshot.getParasiteState().getId());
        assertEquals("host_guard_01", restoredSnapshot.getActiveHostState().getId());

        // 7. Terminate & Complete Run with Multi-Table Atomic Archiving
        runService.endRun(runId, true); // Victory!

        assertFalse(runService.hasActiveRun(runId), "Run should no longer be active in memory");
        assertFalse(saveGameService.hasActiveSave(playerId), "Save game slot must be automatically cleaned up upon completion");

        // 8. Global Leaderboard Verification
        List<LeaderboardEntryDto> topScores = leaderboardService.getGlobalLeaderboard(10);
        assertFalse(topScores.isEmpty(), "Leaderboard should not be empty after completed run");

        LeaderboardEntryDto topEntry = topScores.get(0);
        assertEquals(runId, topEntry.getRunId());
        assertEquals(username, topEntry.getUsername());
        assertTrue(topEntry.getTotalScore() >= 0, "Completed run score must be non-negative");
        assertTrue(topEntry.isCompleted(), "Run must be marked as completed");

        // 9. Player Run History Verification
        List<LeaderboardEntryDto> playerHistory = leaderboardService.getPlayerHistory(playerId);
        assertEquals(1, playerHistory.size());
        assertEquals(runId, playerHistory.get(0).getRunId());

        // 10. Run Telemetry & Analytics Verification
        Map<String, Object> analytics = leaderboardService.getAnalytics();
        assertNotNull(analytics);
        assertTrue(analytics.containsKey("hosts"));

        @SuppressWarnings("unchecked")
        Map<String, Object> hosts = (Map<String, Object>) analytics.get("hosts");
        assertNotNull(hosts);
        assertTrue(hosts.containsKey("GUARD"), "Telemetry should capture GUARD host usage");
    }

    @Test
    @DisplayName("Administrative content tuning, salted authentication security, and score purge flow")
    void testAdminContentManagementAndAuthenticationSecurity()
            throws ValidationException, DatabaseException, AuthenticationException, ResourceNotFoundException {

        String adminUser = "overseer_supreme";
        String adminPass = "V1scera$tr0ngP@ss2026!";

        // 1. Admin Registration & Cryptographic Hashing
        adminService.registerAdmin(adminUser, adminPass);

        // 2. Successful Authentication
        boolean authenticated = adminService.authenticate(adminUser, adminPass);
        assertTrue(authenticated, "Admin authentication should succeed with correct password");

        // 3. Failed Authentication on Wrong Password
        assertThrows(AuthenticationException.class, () -> {
            adminService.authenticate(adminUser, "WrongPassword123!");
        }, "Wrong password should throw AuthenticationException");

        // 4. Query Seeded Content Definitions
        List<ContentDefinitionEntity> contentList = adminService.getAllContent();
        assertFalse(contentList.isEmpty(), "Content definitions should be populated by migration V002");

        // 5. Update Content Definition Balance
        ContentUpdateDto update = new ContentUpdateDto("GUARD", 35, 4, 0.75, 0);
        adminService.updateGameContent(update);

        Optional<ContentDefinitionEntity> guardDef = contentService.getContentByName("GUARD");
        assertTrue(guardDef.isPresent());
        assertEquals(35, guardDef.get().getBaseHp());
        assertEquals(4, guardDef.get().getCooldown());
        assertEquals(0.75, guardDef.get().getAccuracy());

        // 6. Test Score Purge Functionality
        ProfileDto player = profileService.createProfile("PurgeTargetUser");
        CreateRunRequest req = new CreateRunRequest(111222L, player.getPlayerId(), "BAT", false);
        RunResponse run = runService.startNewRun(req);
        runService.endRun(run.getRunId(), false);

        // Verify run exists on leaderboard
        List<LeaderboardEntryDto> scoresBeforePurge = leaderboardService.getPlayerHistory(player.getPlayerId());
        assertEquals(1, scoresBeforePurge.size());

        // Purge run via AdminService
        adminService.purgeInvalidScore(run.getRunId());

        // Verify run is removed from leaderboard
        List<LeaderboardEntryDto> scoresAfterPurge = leaderboardService.getPlayerHistory(player.getPlayerId());
        assertTrue(scoresAfterPurge.isEmpty(), "Purged run should no longer appear on the leaderboard");
    }

    @Test
    @DisplayName("Security filter intercepts tampered magic header and unauthorized class deserialization")
    void testSnapshotSecurityFilterAndTamperResistance() throws IOException, SnapshotException {
        Parasite parasite = new Parasite("p_sec_01", new Position(1, 1));
        GuardHost host = new GuardHost("host_sec_01", new Position(1, 1));
        RunSnapshot validSnapshot = new RunSnapshot(
                1, 12345L, 1, 1, 100, 100,
                parasite, host, new BeliefMap(), List.of(), List.of(), new SeededRandom(12345L)
        );

        byte[] validBytes = snapshotSerializer.serialize(validSnapshot);

        // Case 1: Corrupted Magic Header
        byte[] corruptedHeader = validBytes.clone();
        corruptedHeader[0] = 'B';
        corruptedHeader[1] = 'A';
        corruptedHeader[2] = 'A';
        corruptedHeader[3] = 'D';

        assertThrows(SnapshotCorruptedException.class, () -> {
            snapshotSerializer.deserialize(corruptedHeader, RunSnapshot.class);
        }, "Corrupted magic header should be rejected");

        // Case 2: Tampered Payload Checksum Mismatch
        byte[] tamperedPayload = validBytes.clone();
        tamperedPayload[tamperedPayload.length - 1] ^= 0xFF; // Invert last payload byte

        assertThrows(SnapshotCorruptedException.class, () -> {
            snapshotSerializer.deserialize(tamperedPayload, RunSnapshot.class);
        }, "Tampered payload with invalid SHA-256 checksum should be rejected");

        // Case 3: Whitelist filter blocks forbidden classes (e.g., java.io.File)
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
            oos.writeObject(new File("malicious_exploit.exe"));
        }
        byte[] maliciousClassBytes = baos.toByteArray();

        assertThrows(SnapshotException.class, () -> {
            snapshotSerializer.deserialize(maliciousClassBytes, RunSnapshot.class);
        }, "Deserialization of untrusted class must be blocked by SnapshotFilter");
    }

    @Test
    @DisplayName("Run session boundary conditions: invalid commands and missing sessions throw domain exceptions")
    void testRunSessionErrorHandlingAndBoundaries() throws ValidationException, DatabaseException {
        // Command against non-existent run
        assertThrows(RunNotFoundException.class, () -> {
            runService.processCommand("non_existent_run_id", new CommandRequest("SKIP"));
        });

        // Ending non-existent run
        assertThrows(RunNotFoundException.class, () -> {
            runService.endRun("non_existent_run_id", false);
        });

        // Getting state of non-existent run
        assertThrows(RunNotFoundException.class, () -> {
            runService.getRunState("non_existent_run_id");
        });

        // Blank runId throws ValidationException
        assertThrows(ValidationException.class, () -> {
            runService.processCommand("", new CommandRequest("SKIP"));
        });
        assertThrows(ValidationException.class, () -> {
            runService.processCommand(null, new CommandRequest("SKIP"));
        });

        // Invalid command type against active run session throws ValidationException
        ProfileDto player = profileService.createProfile("BoundaryTestUser");
        CreateRunRequest req = new CreateRunRequest(999L, player.getPlayerId(), "GUARD", false);
        RunResponse activeRun = runService.startNewRun(req);

        assertThrows(ValidationException.class, () -> {
            runService.processCommand(activeRun.getRunId(), new CommandRequest(null));
        });
    }
}
