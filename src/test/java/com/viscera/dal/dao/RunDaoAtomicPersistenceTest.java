package com.viscera.dal.dao;

import com.viscera.api.dto.LeaderboardEntryDto;
import com.viscera.dal.connection.ConnectionPool;
import com.viscera.dal.connection.DatabaseConfig;
import com.viscera.dal.dto.PlayerDto;
import com.viscera.dal.migration.DatabaseMigrator;
import com.viscera.exception.DatabaseException;
import com.viscera.orm.entity.FloorStatEntity;
import com.viscera.orm.entity.GameRunEntity;
import com.viscera.orm.entity.PlayerEntity;
import com.viscera.orm.entity.PossessionEntity;
import com.viscera.orm.entity.RunRelicEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("RunDao Atomic Persistence & Analytics Tests (ANS-06)")
class RunDaoAtomicPersistenceTest {

    private RunDao runDao;
    private ProfileDao profileDao;
    private PlayerDto player;

    @BeforeEach
    void setUp() throws DatabaseException {
        ConnectionPool.initialize(DatabaseConfig.inMemory());
        DatabaseMigrator migrator = new DatabaseMigrator(ConnectionPool.getDataSource());
        migrator.runMigrations();

        runDao = new RunDaoJdbcImpl(ConnectionPool.getDataSource());
        profileDao = new ProfileDaoJdbcImpl(ConnectionPool.getDataSource());

        String playerId = UUID.randomUUID().toString();
        player = new PlayerDto(playerId, "AtomicRunner", Instant.now().toString());
        profileDao.insert(player);
    }

    @AfterEach
    void tearDown() {
        ConnectionPool.closePool();
    }

    @Test
    @DisplayName("Atomically persists a completed run across game_run, floor_stat, possession, and run_relic")
    void testSaveCompletedRunAtomicSuccess() throws DatabaseException, SQLException {
        String runId = UUID.randomUUID().toString();
        PlayerEntity playerEntity = new PlayerEntity(player.getPlayerId(), player.getUsername(), player.getCreatedAt());

        GameRunEntity run = new GameRunEntity(runId, playerEntity, 998877L, Instant.now().toString());
        run.setTotalScore(1500);
        run.setFloorsCleared(4);
        run.setTotalLiesCaught(2);
        run.setCompleted(true);

        FloorStatEntity floor1 = new FloorStatEntity(UUID.randomUUID().toString(), run, 1, 10, 10, 0, 350);
        FloorStatEntity floor2 = new FloorStatEntity(UUID.randomUUID().toString(), run, 2, 12, 11, 1, 380);
        FloorStatEntity floor3 = new FloorStatEntity(UUID.randomUUID().toString(), run, 3, 14, 12, 1, 400);
        FloorStatEntity floor4 = new FloorStatEntity(UUID.randomUUID().toString(), run, 4, 15, 12, 0, 370);
        List<FloorStatEntity> floorStats = List.of(floor1, floor2, floor3, floor4);

        PossessionEntity poss1 = new PossessionEntity(UUID.randomUUID().toString(), run, "GUARD", 15, 50, false);
        PossessionEntity poss2 = new PossessionEntity(UUID.randomUUID().toString(), run, "SCOUT", 20, 25, false);
        List<PossessionEntity> possessions = List.of(poss1, poss2);

        RunRelicEntity relic1 = new RunRelicEntity(UUID.randomUUID().toString(), run, "IRON_PLATING", 1);
        RunRelicEntity relic2 = new RunRelicEntity(UUID.randomUUID().toString(), run, "SENSORY_WEB", 2);
        List<RunRelicEntity> relics = List.of(relic1, relic2);

        // Execute atomic multi-table save
        runDao.saveCompletedRun(run, floorStats, possessions, relics);

        // Verify across all 4 tables directly via SQL
        try (Connection conn = ConnectionPool.getConnection();
             Statement stmt = conn.createStatement()) {

            try (ResultSet rs = stmt.executeQuery("SELECT count(*) FROM game_run WHERE run_id = '" + runId + "';")) {
                assertTrue(rs.next());
                assertEquals(1, rs.getInt(1));
            }

            try (ResultSet rs = stmt.executeQuery("SELECT count(*) FROM floor_stat WHERE run_id = '" + runId + "';")) {
                assertTrue(rs.next());
                assertEquals(4, rs.getInt(1));
            }

            try (ResultSet rs = stmt.executeQuery("SELECT count(*) FROM possession WHERE run_id = '" + runId + "';")) {
                assertTrue(rs.next());
                assertEquals(2, rs.getInt(1));
            }

            try (ResultSet rs = stmt.executeQuery("SELECT count(*) FROM run_relic WHERE run_id = '" + runId + "';")) {
                assertTrue(rs.next());
                assertEquals(2, rs.getInt(1));
            }
        }
    }

    @Test
    @DisplayName("Atomic rollback: failure in child inserts rolls back entire transaction (0 rows written)")
    void testSaveCompletedRunRollbackOnFailure() throws SQLException {
        String runId = UUID.randomUUID().toString();
        PlayerEntity playerEntity = new PlayerEntity(player.getPlayerId(), player.getUsername(), player.getCreatedAt());

        GameRunEntity run = new GameRunEntity(runId, playerEntity, 12345L, Instant.now().toString());
        run.setCompleted(true);

        FloorStatEntity validFloor = new FloorStatEntity(UUID.randomUUID().toString(), run, 1, 10, 10, 0, 300);

        // Create duplicate possession ID to deliberately cause a PRIMARY KEY constraint violation
        String duplicateId = UUID.randomUUID().toString();
        PossessionEntity poss1 = new PossessionEntity(duplicateId, run, "GUARD", 5, 10, false);
        PossessionEntity poss2 = new PossessionEntity(duplicateId, run, "SCOUT", 5, 10, false); // DUPLICATE ID

        assertThrows(DatabaseException.class, () -> {
            runDao.saveCompletedRun(run, List.of(validFloor), List.of(poss1, poss2), List.of());
        });

        // Verify transaction was rolled back: ZERO rows written in game_run and floor_stat
        try (Connection conn = ConnectionPool.getConnection();
             Statement stmt = conn.createStatement()) {

            try (ResultSet rs = stmt.executeQuery("SELECT count(*) FROM game_run WHERE run_id = '" + runId + "';")) {
                assertTrue(rs.next());
                assertEquals(0, rs.getInt(1), "game_run record must be rolled back");
            }

            try (ResultSet rs = stmt.executeQuery("SELECT count(*) FROM floor_stat WHERE run_id = '" + runId + "';")) {
                assertTrue(rs.next());
                assertEquals(0, rs.getInt(1), "floor_stat records must be rolled back");
            }

            try (ResultSet rs = stmt.executeQuery("SELECT count(*) FROM possession WHERE run_id = '" + runId + "';")) {
                assertTrue(rs.next());
                assertEquals(0, rs.getInt(1), "possession records must be rolled back");
            }
        }
    }

    @Test
    @DisplayName("Query top scores for leaderboard rankings")
    void testGetTopScores() throws DatabaseException {
        PlayerEntity playerEntity = new PlayerEntity(player.getPlayerId(), player.getUsername(), player.getCreatedAt());

        // Run 1: Score 500
        GameRunEntity r1 = new GameRunEntity(UUID.randomUUID().toString(), playerEntity, 100L, Instant.now().toString());
        r1.setTotalScore(500);
        r1.setFloorsCleared(2);
        r1.setCompleted(true);
        runDao.saveCompletedRun(r1, List.of(), List.of(), List.of());

        // Run 2: Score 1200
        GameRunEntity r2 = new GameRunEntity(UUID.randomUUID().toString(), playerEntity, 200L, Instant.now().toString());
        r2.setTotalScore(1200);
        r2.setFloorsCleared(4);
        r2.setCompleted(true);
        runDao.saveCompletedRun(r2, List.of(), List.of(), List.of());

        // Run 3: Incomplete run (should not appear on leaderboard)
        GameRunEntity r3 = new GameRunEntity(UUID.randomUUID().toString(), playerEntity, 300L, Instant.now().toString());
        r3.setTotalScore(800);
        r3.setFloorsCleared(3);
        r3.setCompleted(false);
        runDao.saveCompletedRun(r3, List.of(), List.of(), List.of());

        List<LeaderboardEntryDto> leaderboard = runDao.getTopScores(10);
        assertEquals(2, leaderboard.size());
        assertEquals(1200, leaderboard.get(0).getTotalScore());
        assertEquals(500, leaderboard.get(1).getTotalScore());
        assertEquals("AtomicRunner", leaderboard.get(0).getUsername());
    }

    @Test
    @DisplayName("Query host usage analytics aggregate statistics")
    void testGetHostUsageStats() throws DatabaseException {
        PlayerEntity playerEntity = new PlayerEntity(player.getPlayerId(), player.getUsername(), player.getCreatedAt());

        GameRunEntity run1 = new GameRunEntity(UUID.randomUUID().toString(), playerEntity, 111L, Instant.now().toString());
        run1.setCompleted(true);
        PossessionEntity p1 = new PossessionEntity(UUID.randomUUID().toString(), run1, "GUARD", 10, 40, false);
        PossessionEntity p2 = new PossessionEntity(UUID.randomUUID().toString(), run1, "SCOUT", 20, 10, true);
        runDao.saveCompletedRun(run1, List.of(), List.of(p1, p2), List.of());

        GameRunEntity run2 = new GameRunEntity(UUID.randomUUID().toString(), playerEntity, 222L, Instant.now().toString());
        run2.setCompleted(true);
        PossessionEntity p3 = new PossessionEntity(UUID.randomUUID().toString(), run2, "GUARD", 14, 60, false);
        runDao.saveCompletedRun(run2, List.of(), List.of(p3), List.of());

        Map<String, Object> stats = runDao.getHostUsageStats();
        assertNotNull(stats);
        assertEquals(3, stats.get("totalPossessions"));

        @SuppressWarnings("unchecked")
        Map<String, Object> hosts = (Map<String, Object>) stats.get("hosts");
        assertNotNull(hosts);
        assertTrue(hosts.containsKey("GUARD"));
        assertTrue(hosts.containsKey("SCOUT"));

        @SuppressWarnings("unchecked")
        Map<String, Object> guardData = (Map<String, Object>) hosts.get("GUARD");
        assertEquals(2, guardData.get("totalPossessions"));
        assertEquals(12.0, (Double) guardData.get("avgTurnsHeld"), 0.01);
        assertEquals(50.0, (Double) guardData.get("avgDamageAbsorbed"), 0.01);
        assertEquals(0, guardData.get("totalEjections"));

        @SuppressWarnings("unchecked")
        Map<String, Object> scoutData = (Map<String, Object>) hosts.get("SCOUT");
        assertEquals(1, scoutData.get("totalPossessions"));
        assertEquals(1, scoutData.get("totalEjections"));
    }
}
