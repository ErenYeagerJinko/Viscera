package com.viscera.service;

import com.viscera.api.dto.LeaderboardEntryDto;
import com.viscera.dal.connection.ConnectionPool;
import com.viscera.dal.connection.DatabaseConfig;
import com.viscera.dal.dao.ProfileDao;
import com.viscera.dal.dao.ProfileDaoJdbcImpl;
import com.viscera.dal.dao.RunDao;
import com.viscera.dal.dao.RunDaoJdbcImpl;
import com.viscera.dal.dto.PlayerDto;
import com.viscera.dal.migration.DatabaseMigrator;
import com.viscera.exception.DatabaseException;
import com.viscera.exception.ValidationException;
import com.viscera.orm.entity.GameRunEntity;
import com.viscera.orm.entity.PlayerEntity;
import com.viscera.orm.entity.PossessionEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("LeaderboardService Business Logic Tests (ANS-07)")
class LeaderboardServiceTest {

    private LeaderboardService leaderboardService;
    private RunDao runDao;
    private ProfileDao profileDao;

    @BeforeEach
    void setUp() throws DatabaseException {
        ConnectionPool.initialize(DatabaseConfig.inMemory());
        DatabaseMigrator migrator = new DatabaseMigrator(ConnectionPool.getDataSource());
        migrator.runMigrations();
        runDao = new RunDaoJdbcImpl(ConnectionPool.getDataSource());
        profileDao = new ProfileDaoJdbcImpl(ConnectionPool.getDataSource());
        leaderboardService = new LeaderboardServiceImpl(runDao);
    }

    @AfterEach
    void tearDown() {
        ConnectionPool.closePool();
    }

    @Test
    @DisplayName("Retrieve top scores returns ranked leaderboard entries")
    void testGetGlobalLeaderboard() throws DatabaseException, ValidationException {
        String playerId = UUID.randomUUID().toString();
        PlayerDto player = new PlayerDto(playerId, "LeaderRunner", Instant.now().toString());
        profileDao.insert(player);

        PlayerEntity playerEntity = new PlayerEntity(player.getPlayerId(), player.getUsername(), player.getCreatedAt());

        GameRunEntity run1 = new GameRunEntity(UUID.randomUUID().toString(), playerEntity, 12345L, Instant.now().toString());
        run1.setTotalScore(1000);
        run1.setFloorsCleared(3);
        run1.setTotalLiesCaught(5);
        run1.setCompleted(true);

        GameRunEntity run2 = new GameRunEntity(UUID.randomUUID().toString(), playerEntity, 67890L, Instant.now().toString());
        run2.setTotalScore(2500);
        run2.setFloorsCleared(5);
        run2.setTotalLiesCaught(8);
        run2.setCompleted(true);

        runDao.saveCompletedRun(run1, Collections.emptyList(), Collections.emptyList(), Collections.emptyList());
        runDao.saveCompletedRun(run2, Collections.emptyList(), Collections.emptyList(), Collections.emptyList());

        List<LeaderboardEntryDto> topScores = leaderboardService.getGlobalLeaderboard(10);
        assertNotNull(topScores);
        assertEquals(2, topScores.size());
        assertEquals(2500, topScores.get(0).getTotalScore());
        assertEquals(1000, topScores.get(1).getTotalScore());
    }

    @Test
    @DisplayName("Leaderboard limit validation rejects zero or negative limits")
    void testLeaderboardLimitValidation() {
        assertThrows(ValidationException.class, () -> leaderboardService.getGlobalLeaderboard(0));
        assertThrows(ValidationException.class, () -> leaderboardService.getGlobalLeaderboard(-5));
    }

    @Test
    @DisplayName("Retrieve player personal run history")
    void testGetPlayerHistory() throws DatabaseException, ValidationException {
        String playerId = UUID.randomUUID().toString();
        PlayerDto player = new PlayerDto(playerId, "HistoryRunner", Instant.now().toString());
        profileDao.insert(player);

        PlayerEntity playerEntity = new PlayerEntity(player.getPlayerId(), player.getUsername(), player.getCreatedAt());

        GameRunEntity run = new GameRunEntity(UUID.randomUUID().toString(), playerEntity, 99999L, Instant.now().toString());
        run.setTotalScore(1800);
        run.setFloorsCleared(4);
        run.setTotalLiesCaught(3);
        run.setCompleted(true);

        runDao.saveCompletedRun(run, Collections.emptyList(), Collections.emptyList(), Collections.emptyList());

        List<LeaderboardEntryDto> history = leaderboardService.getPlayerHistory(playerId);
        assertEquals(1, history.size());
        assertEquals("HistoryRunner", history.get(0).getUsername());
        assertEquals(1800, history.get(0).getTotalScore());
    }

    @Test
    @DisplayName("Player history rejects null or blank player ID")
    void testPlayerHistoryValidation() {
        assertThrows(ValidationException.class, () -> leaderboardService.getPlayerHistory(null));
        assertThrows(ValidationException.class, () -> leaderboardService.getPlayerHistory("   "));
    }

    @Test
    @DisplayName("Retrieve telemetry analytics across possessions")
    void testGetAnalytics() throws DatabaseException {
        String playerId = UUID.randomUUID().toString();
        PlayerDto player = new PlayerDto(playerId, "AnalyticsRunner", Instant.now().toString());
        profileDao.insert(player);

        PlayerEntity playerEntity = new PlayerEntity(player.getPlayerId(), player.getUsername(), player.getCreatedAt());
        String runId = UUID.randomUUID().toString();
        GameRunEntity run = new GameRunEntity(runId, playerEntity, 11111L, Instant.now().toString());
        run.setTotalScore(1200);
        run.setFloorsCleared(2);
        run.setTotalLiesCaught(2);
        run.setCompleted(true);

        PossessionEntity possession = new PossessionEntity(UUID.randomUUID().toString(), run, "GUARD", 15, 20, false);

        runDao.saveCompletedRun(run, Collections.emptyList(), List.of(possession), Collections.emptyList());

        Map<String, Object> analytics = leaderboardService.getAnalytics();
        assertNotNull(analytics);
        assertTrue(analytics.containsKey("totalPossessions"));
        assertTrue(analytics.containsKey("hosts"));
        Map<?, ?> hosts = (Map<?, ?>) analytics.get("hosts");
        assertTrue(hosts.containsKey("GUARD"));
    }
}
