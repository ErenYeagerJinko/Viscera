package com.viscera.dal.dao;

import com.viscera.dal.connection.ConnectionPool;
import com.viscera.dal.connection.DatabaseConfig;
import com.viscera.dal.dto.PlayerDto;
import com.viscera.dal.migration.DatabaseMigrator;
import com.viscera.exception.DatabaseException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("ProfileDao Plain JDBC Tests (ANS-05)")
class ProfileDaoTest {

    private ProfileDao profileDao;

    @BeforeEach
    void setUp() throws DatabaseException {
        ConnectionPool.initialize(DatabaseConfig.inMemory());
        DatabaseMigrator migrator = new DatabaseMigrator(ConnectionPool.getDataSource());
        migrator.runMigrations();
        profileDao = new ProfileDaoJdbcImpl(ConnectionPool.getDataSource());
    }

    @AfterEach
    void tearDown() {
        ConnectionPool.closePool();
    }

    @Test
    @DisplayName("Insert and find player profile with settings by ID")
    void testInsertAndFindById() throws DatabaseException {
        String playerId = UUID.randomUUID().toString();
        String username = "StealthOperative";
        String createdAt = Instant.now().toString();

        PlayerDto player = new PlayerDto(playerId, username, createdAt, 90, "{\"UP\":\"W\"}", true, false);
        profileDao.insert(player);

        Optional<PlayerDto> result = profileDao.findById(playerId);
        assertTrue(result.isPresent());
        PlayerDto found = result.get();
        assertEquals(playerId, found.getPlayerId());
        assertEquals(username, found.getUsername());
        assertEquals(90, found.getVolume());
        assertTrue(found.isColorblindMode());
        assertFalse(found.isReducedMotion());
    }

    @Test
    @DisplayName("Find player profile by unique username")
    void testFindByUsername() throws DatabaseException {
        String playerId = UUID.randomUUID().toString();
        String username = "ParasiteHunter";
        PlayerDto player = new PlayerDto(playerId, username, Instant.now().toString());
        profileDao.insert(player);

        Optional<PlayerDto> found = profileDao.findByUsername(username);
        assertTrue(found.isPresent());
        assertEquals(playerId, found.get().getPlayerId());

        Optional<PlayerDto> notFound = profileDao.findByUsername("NonExistentUser");
        assertTrue(notFound.isEmpty());
    }

    @Test
    @DisplayName("Find all player profiles ordered by created_at descending")
    void testFindAll() throws DatabaseException {
        PlayerDto p1 = new PlayerDto(UUID.randomUUID().toString(), "User1", "2026-11-20T10:00:00Z");
        PlayerDto p2 = new PlayerDto(UUID.randomUUID().toString(), "User2", "2026-11-20T11:00:00Z");
        profileDao.insert(p1);
        profileDao.insert(p2);

        List<PlayerDto> all = profileDao.findAll();
        assertEquals(2, all.size());
        assertEquals("User2", all.get(0).getUsername());
        assertEquals("User1", all.get(1).getUsername());
    }

    @Test
    @DisplayName("Update player username and settings preferences")
    void testUpdatePlayer() throws DatabaseException {
        String playerId = UUID.randomUUID().toString();
        PlayerDto player = new PlayerDto(playerId, "InitialName", Instant.now().toString(), 80, "{}", false, false);
        profileDao.insert(player);

        player.setUsername("UpdatedName");
        player.setVolume(50);
        player.setColorblindMode(true);
        player.setReducedMotion(true);
        profileDao.update(player);

        PlayerDto updated = profileDao.findById(playerId).orElseThrow();
        assertEquals("UpdatedName", updated.getUsername());
        assertEquals(50, updated.getVolume());
        assertTrue(updated.isColorblindMode());
        assertTrue(updated.isReducedMotion());
    }

    @Test
    @DisplayName("Delete player profile cascades and removes player and setting records")
    void testDeletePlayer() throws DatabaseException {
        String playerId = UUID.randomUUID().toString();
        PlayerDto player = new PlayerDto(playerId, "ToDelete", Instant.now().toString());
        profileDao.insert(player);

        assertTrue(profileDao.findById(playerId).isPresent());

        profileDao.delete(playerId);
        assertTrue(profileDao.findById(playerId).isEmpty());
    }
}
