package com.viscera.service;

import com.viscera.dal.connection.ConnectionPool;
import com.viscera.dal.connection.DatabaseConfig;
import com.viscera.dal.dao.ProfileDao;
import com.viscera.dal.dao.ProfileDaoJdbcImpl;
import com.viscera.dal.dao.SaveGameDao;
import com.viscera.dal.dao.SaveGameDaoJdbcImpl;
import com.viscera.dal.dto.PlayerDto;
import com.viscera.dal.migration.DatabaseMigrator;
import com.viscera.exception.DatabaseException;
import com.viscera.exception.ValidationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("SaveGameService & SnapshotService Business Logic Tests (ANS-07)")
class SaveGameServiceTest {

    private SaveGameService saveGameService;
    private SnapshotService snapshotService;
    private ProfileDao profileDao;

    @BeforeEach
    void setUp() throws DatabaseException {
        ConnectionPool.initialize(DatabaseConfig.inMemory());
        DatabaseMigrator migrator = new DatabaseMigrator(ConnectionPool.getDataSource());
        migrator.runMigrations();

        SaveGameDao saveGameDao = new SaveGameDaoJdbcImpl(ConnectionPool.getDataSource());
        saveGameService = new SaveGameServiceImpl(saveGameDao);
        snapshotService = new SnapshotServiceImpl(saveGameService);
        profileDao = new ProfileDaoJdbcImpl(ConnectionPool.getDataSource());
    }

    @AfterEach
    void tearDown() {
        ConnectionPool.closePool();
    }

    @Test
    @DisplayName("Successfully save, load, check, and delete binary game state")
    void testSaveLoadAndDelete() throws DatabaseException, ValidationException {
        String playerId = UUID.randomUUID().toString();
        profileDao.insert(new PlayerDto(playerId, "SnapshotPilot", Instant.now().toString()));

        assertFalse(saveGameService.hasActiveSave(playerId));
        assertFalse(snapshotService.hasActiveSave(playerId));

        byte[] snapshotData = "VISCERA_BINARY_SNAPSHOT_V1_PAYLOAD".getBytes(StandardCharsets.UTF_8);
        saveGameService.saveGame(playerId, snapshotData, 1);

        assertTrue(saveGameService.hasActiveSave(playerId));
        assertTrue(snapshotService.hasActiveSave(playerId));

        Optional<byte[]> loaded = saveGameService.loadGame(playerId);
        assertTrue(loaded.isPresent());
        assertArrayEquals(snapshotData, loaded.get());

        // SnapshotService delegate check
        Optional<byte[]> loadedViaSnapshot = snapshotService.loadGame(playerId);
        assertTrue(loadedViaSnapshot.isPresent());
        assertArrayEquals(snapshotData, loadedViaSnapshot.get());

        // Delete
        saveGameService.deleteSave(playerId);
        assertFalse(saveGameService.hasActiveSave(playerId));
        assertTrue(saveGameService.loadGame(playerId).isEmpty());
    }

    @Test
    @DisplayName("SaveGame validation rejects null/empty playerId, empty data, or invalid version")
    void testSaveGameValidation() {
        byte[] validData = new byte[]{1, 2, 3};

        assertThrows(ValidationException.class, () -> saveGameService.saveGame(null, validData, 1));
        assertThrows(ValidationException.class, () -> saveGameService.saveGame("  ", validData, 1));
        assertThrows(ValidationException.class, () -> saveGameService.saveGame("p1", null, 1));
        assertThrows(ValidationException.class, () -> saveGameService.saveGame("p1", new byte[0], 1));
        assertThrows(ValidationException.class, () -> saveGameService.saveGame("p1", validData, 0));
        assertThrows(ValidationException.class, () -> saveGameService.saveGame("p1", validData, -1));
    }
}
