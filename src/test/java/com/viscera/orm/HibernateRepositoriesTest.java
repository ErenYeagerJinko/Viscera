package com.viscera.orm;

import com.viscera.api.dto.LeaderboardEntryDto;
import com.viscera.dal.connection.ConnectionPool;
import com.viscera.dal.connection.DatabaseConfig;
import com.viscera.dal.dao.ProfileDao;
import com.viscera.dal.dto.PlayerDto;
import com.viscera.dal.migration.DatabaseMigrator;
import com.viscera.exception.DatabaseException;
import com.viscera.orm.config.HibernateUtil;
import com.viscera.orm.entity.AdminAccountEntity;
import com.viscera.orm.entity.ContentDefinitionEntity;
import com.viscera.orm.entity.FloorStatEntity;
import com.viscera.orm.entity.GameRunEntity;
import com.viscera.orm.entity.PlayerEntity;
import com.viscera.orm.entity.PossessionEntity;
import com.viscera.orm.entity.RunRelicEntity;
import com.viscera.orm.entity.SaveGameEntity;
import com.viscera.orm.repository.FallbackDaoSupport;
import com.viscera.orm.repository.HibernateAdminAccountRepository;
import com.viscera.orm.repository.HibernateContentDefinitionRepository;
import com.viscera.orm.repository.HibernateGameRunRepository;
import com.viscera.orm.repository.HibernatePlayerRepository;
import com.viscera.orm.repository.HibernateSaveGameRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisplayName("Hibernate ORM Repositories & Fallback Tests")
class HibernateRepositoriesTest {

    private HibernatePlayerRepository playerRepo;
    private HibernateGameRunRepository runRepo;
    private HibernateSaveGameRepository saveRepo;
    private HibernateAdminAccountRepository adminRepo;
    private HibernateContentDefinitionRepository contentRepo;

    @BeforeEach
    void setUp() throws DatabaseException {
        ConnectionPool.initialize(DatabaseConfig.inMemory());
        new DatabaseMigrator(ConnectionPool.getDataSource()).runMigrations();
        HibernateUtil.getSessionFactory(ConnectionPool.getDataSource());

        playerRepo = new HibernatePlayerRepository();
        runRepo = new HibernateGameRunRepository();
        saveRepo = new HibernateSaveGameRepository();
        adminRepo = new HibernateAdminAccountRepository();
        contentRepo = new HibernateContentDefinitionRepository();
    }

    @AfterEach
    void tearDown() {
        HibernateUtil.shutdown();
        ConnectionPool.closePool();
    }

    @Test
    @DisplayName("HibernatePlayerRepository supports full CRUD with settings")
    void testPlayerRepositoryCrud() throws DatabaseException {
        String id = UUID.randomUUID().toString();
        PlayerDto dto = new PlayerDto(id, "OrmTester", Instant.now().toString(), 65, "{\"up\":\"W\"}", true, false);
        playerRepo.insert(dto);

        Optional<PlayerDto> byId = playerRepo.findById(id);
        assertTrue(byId.isPresent());
        assertEquals("OrmTester", byId.get().getUsername());
        assertEquals(65, byId.get().getVolume());
        assertTrue(byId.get().isColorblindMode());

        Optional<PlayerDto> byName = playerRepo.findByUsername("OrmTester");
        assertTrue(byName.isPresent());
        assertEquals(id, byName.get().getPlayerId());

        dto.setUsername("OrmTesterRenamed");
        dto.setVolume(40);
        dto.setReducedMotion(true);
        playerRepo.update(dto);

        PlayerDto updated = playerRepo.findById(id).orElseThrow();
        assertEquals("OrmTesterRenamed", updated.getUsername());
        assertEquals(40, updated.getVolume());
        assertTrue(updated.isReducedMotion());
        assertFalse(playerRepo.findAll().isEmpty());

        playerRepo.delete(id);
        assertTrue(playerRepo.findById(id).isEmpty());
    }

    @Test
    @DisplayName("HibernateGameRunRepository persists cascaded run and computes leaderboard & host stats")
    void testGameRunRepositoryLifecycle() throws DatabaseException {
        String playerId = UUID.randomUUID().toString();
        playerRepo.insert(new PlayerDto(playerId, "RunHero", Instant.now().toString()));

        String runId = UUID.randomUUID().toString();
        PlayerEntity playerRef = new PlayerEntity();
        playerRef.setPlayerId(playerId);

        GameRunEntity run = new GameRunEntity(runId, playerRef, 999L, Instant.now().toString());
        run.setTotalScore(1850);
        run.setFloorsCleared(5);
        run.setTotalLiesCaught(2);
        run.setCompleted(true);

        FloorStatEntity floorStat = new FloorStatEntity(UUID.randomUUID().toString(), run, 1, 20, 25, 1, 520);
        PossessionEntity possession = new PossessionEntity(UUID.randomUUID().toString(), run, "GUARD", 20, 12, false);
        RunRelicEntity relic = new RunRelicEntity(UUID.randomUUID().toString(), run, "IRON_PLATING", 1);

        runRepo.saveCompletedRun(run, List.of(floorStat), List.of(possession), List.of(relic));

        Optional<GameRunEntity> found = runRepo.findById(runId);
        assertTrue(found.isPresent());
        assertEquals(1850, found.get().getTotalScore());
        assertEquals(playerId, found.get().getPlayer().getPlayerId());

        List<LeaderboardEntryDto> top = runRepo.getTopScores(10);
        assertEquals(1, top.size());
        assertEquals("RunHero", top.get(0).getUsername());
        assertEquals(1850, top.get(0).getTotalScore());

        List<LeaderboardEntryDto> history = runRepo.getPlayerHistory(playerId);
        assertEquals(1, history.size());

        Map<String, Object> hostStats = runRepo.getHostUsageStats();
        assertEquals(1, hostStats.get("totalPossessions"));
        assertTrue(((Map<?, ?>) hostStats.get("hosts")).containsKey("GUARD"));
    }

    @Test
    @DisplayName("HibernateSaveGameRepository handles save upsert, load, exists, and delete")
    void testSaveGameRepository() throws DatabaseException {
        String playerId = UUID.randomUUID().toString();
        playerRepo.insert(new PlayerDto(playerId, "SavePlayer", Instant.now().toString()));

        assertFalse(saveRepo.hasActiveSave(playerId));

        byte[] firstPayload = "state-v1".getBytes(StandardCharsets.UTF_8);
        saveRepo.saveSnapshot(playerId, firstPayload, 1);
        assertTrue(saveRepo.hasActiveSave(playerId));
        assertArrayEquals(firstPayload, saveRepo.loadSnapshot(playerId).orElseThrow());

        byte[] secondPayload = "state-v2".getBytes(StandardCharsets.UTF_8);
        saveRepo.saveSnapshot(playerId, secondPayload, 2);
        Optional<SaveGameEntity> saved = saveRepo.findByPlayerId(playerId);
        assertTrue(saved.isPresent());
        assertEquals(2, saved.get().getGeneratorVersion());
        assertArrayEquals(secondPayload, saved.get().getSnapshotBytes());

        saveRepo.deleteSnapshot(playerId);
        assertFalse(saveRepo.hasActiveSave(playerId));
    }

    @Test
    @DisplayName("HibernateAdminAccountRepository & HibernateContentDefinitionRepository work end-to-end")
    void testAdminAndContentRepositories() throws DatabaseException {
        String adminId = UUID.randomUUID().toString();
        String adminUser = "orm_admin_" + System.currentTimeMillis();
        adminRepo.insertAdmin(new AdminAccountEntity(adminId, adminUser, "hash123", "salt123", null));

        assertTrue(adminRepo.findByUsername(adminUser).isPresent());
        assertTrue(adminRepo.findById(adminId).isPresent());

        String loginTime = Instant.now().toString();
        adminRepo.updateLastLogin(adminId, loginTime);
        assertEquals(loginTime, adminRepo.findById(adminId).orElseThrow().getLastLogin());

        String contentId = UUID.randomUUID().toString();
        String contentName = "ORM_TEST_HOST_" + System.currentTimeMillis();
        ContentDefinitionEntity def = new ContentDefinitionEntity(contentId, "HOST", contentName, 100, 3, 0.85, 50);
        contentRepo.insertContent(def);

        assertTrue(contentRepo.findByName(contentName).isPresent());
        def.setBaseHp(125);
        contentRepo.updateContent(def);
        assertEquals(125, contentRepo.findById(contentId).orElseThrow().getBaseHp());
        assertFalse(contentRepo.getAllContent().isEmpty());
    }

    @Test
    @DisplayName("FallbackDaoSupport delegates to primary and falls back to ORM on DatabaseException")
    void testFallbackDaoSupport() throws DatabaseException {
        ProfileDao primary = Mockito.mock(ProfileDao.class);
        ProfileDao fallback = Mockito.mock(ProfileDao.class);
        PlayerDto expected = new PlayerDto("p1", "FallbackUser", "2026-12-01T00:00:00Z");

        when(primary.findById("p1")).thenThrow(new DatabaseException("JDBC failure"));
        when(fallback.findById("p1")).thenReturn(Optional.of(expected));

        ProfileDao wrapped = FallbackDaoSupport.wrap(ProfileDao.class, primary, fallback);
        Optional<PlayerDto> result = wrapped.findById("p1");

        assertTrue(result.isPresent());
        assertEquals("FallbackUser", result.get().getUsername());
        verify(primary).findById("p1");
        verify(fallback).findById("p1");
    }
}
