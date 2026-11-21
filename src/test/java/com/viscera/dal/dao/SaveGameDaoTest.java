package com.viscera.dal.dao;

import com.viscera.dal.connection.ConnectionPool;
import com.viscera.dal.connection.DatabaseConfig;
import com.viscera.dal.dto.PlayerDto;
import com.viscera.dal.migration.DatabaseMigrator;
import com.viscera.exception.DatabaseException;
import com.viscera.orm.entity.SaveGameEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("SaveGameDao Plain JDBC Tests (ANS-05)")
class SaveGameDaoTest {

    private SaveGameDao saveGameDao;
    private ProfileDao profileDao;
    private String playerId;

    @BeforeEach
    void setUp() throws DatabaseException {
        ConnectionPool.initialize(DatabaseConfig.inMemory());
        DatabaseMigrator migrator = new DatabaseMigrator(ConnectionPool.getDataSource());
        migrator.runMigrations();

        saveGameDao = new SaveGameDaoJdbcImpl(ConnectionPool.getDataSource());
        profileDao = new ProfileDaoJdbcImpl(ConnectionPool.getDataSource());

        playerId = UUID.randomUUID().toString();
        profileDao.insert(new PlayerDto(playerId, "SaveTester", Instant.now().toString()));
    }

    @AfterEach
    void tearDown() {
        ConnectionPool.closePool();
    }

    @Test
    @DisplayName("Save and load raw binary snapshot BLOB")
    void testSaveAndLoadSnapshot() throws DatabaseException {
        byte[] payload = new byte[]{0x10, 0x20, 0x30, 0x40, (byte) 0xAA, (byte) 0xBB, (byte) 0xCC};

        assertFalse(saveGameDao.hasActiveSave(playerId));

        saveGameDao.saveSnapshot(playerId, payload, 1);

        assertTrue(saveGameDao.hasActiveSave(playerId));

        Optional<byte[]> loaded = saveGameDao.loadSnapshot(playerId);
        assertTrue(loaded.isPresent());
        assertArrayEquals(payload, loaded.get());

        Optional<SaveGameEntity> entity = saveGameDao.findByPlayerId(playerId);
        assertTrue(entity.isPresent());
        assertEquals(playerId, entity.get().getPlayerId());
        assertEquals(1, entity.get().getGeneratorVersion());
        assertArrayEquals(payload, entity.get().getSnapshotBytes());
    }

    @Test
    @DisplayName("Save snapshot updates existing record on conflict for same player")
    void testSnapshotUpsert() throws DatabaseException {
        byte[] payload1 = new byte[]{0x01, 0x02, 0x03};
        byte[] payload2 = new byte[]{0x0A, 0x0B, 0x0C, 0x0D};

        saveGameDao.saveSnapshot(playerId, payload1, 1);
        assertArrayEquals(payload1, saveGameDao.loadSnapshot(playerId).orElseThrow());

        // Upsert new payload
        saveGameDao.saveSnapshot(playerId, payload2, 2);
        assertArrayEquals(payload2, saveGameDao.loadSnapshot(playerId).orElseThrow());
        assertEquals(2, saveGameDao.findByPlayerId(playerId).orElseThrow().getGeneratorVersion());
    }

    @Test
    @DisplayName("Delete snapshot clears saved slot")
    void testDeleteSnapshot() throws DatabaseException {
        byte[] payload = new byte[]{0x7F, 0x6E, 0x5D};
        saveGameDao.saveSnapshot(playerId, payload, 1);
        assertTrue(saveGameDao.hasActiveSave(playerId));

        saveGameDao.deleteSnapshot(playerId);
        assertFalse(saveGameDao.hasActiveSave(playerId));
        assertTrue(saveGameDao.loadSnapshot(playerId).isEmpty());
    }
}
