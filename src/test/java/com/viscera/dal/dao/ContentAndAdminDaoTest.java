package com.viscera.dal.dao;

import com.viscera.dal.connection.ConnectionPool;
import com.viscera.dal.connection.DatabaseConfig;
import com.viscera.dal.migration.DatabaseMigrator;
import com.viscera.exception.DatabaseException;
import com.viscera.orm.entity.AdminAccountEntity;
import com.viscera.orm.entity.ContentDefinitionEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("ContentDao and AdminDao Plain JDBC Tests (ANS-05)")
class ContentAndAdminDaoTest {

    private ContentDao contentDao;
    private AdminDao adminDao;

    @BeforeEach
    void setUp() throws DatabaseException {
        ConnectionPool.initialize(DatabaseConfig.inMemory());
        DatabaseMigrator migrator = new DatabaseMigrator(ConnectionPool.getDataSource());
        migrator.runMigrations();

        contentDao = new ContentDaoJdbcImpl(ConnectionPool.getDataSource());
        adminDao = new AdminDaoJdbcImpl(ConnectionPool.getDataSource());
    }

    @AfterEach
    void tearDown() {
        ConnectionPool.closePool();
    }

    @Test
    @DisplayName("ContentDao loads pre-seeded content balance definitions")
    void testGetAllContentSeeded() throws DatabaseException {
        List<ContentDefinitionEntity> content = contentDao.getAllContent();
        // 4 hosts + 4 enemies + 6 relics = 14 rows seeded by V002
        assertEquals(14, content.size());

        Optional<ContentDefinitionEntity> guard = contentDao.findByName("GUARD");
        assertTrue(guard.isPresent());
        assertEquals("HOST", guard.get().getEntityType());
        assertEquals(30, guard.get().getBaseHp());
        assertEquals(5, guard.get().getCooldown());

        Optional<ContentDefinitionEntity> crawler = contentDao.findByName("CRAWLER");
        assertTrue(crawler.isPresent());
        assertEquals("ENEMY", crawler.get().getEntityType());
        assertEquals(10, crawler.get().getBaseHp());
    }

    @Test
    @DisplayName("ContentDao updates balance metrics for content definition")
    void testUpdateContent() throws DatabaseException {
        ContentDefinitionEntity guard = contentDao.findByName("GUARD").orElseThrow();
        guard.setBaseHp(35);
        guard.setCooldown(4);
        guard.setCost(15);
        guard.setAccuracy(0.85);

        contentDao.updateContent(guard);

        ContentDefinitionEntity updated = contentDao.findByName("GUARD").orElseThrow();
        assertEquals(35, updated.getBaseHp());
        assertEquals(4, updated.getCooldown());
        assertEquals(15, updated.getCost());
        assertEquals(0.85, updated.getAccuracy(), 0.001);
    }

    @Test
    @DisplayName("AdminDao retrieves seeded root admin and inserts new admin")
    void testAdminDaoOperations() throws DatabaseException {
        // Verify seeded root admin
        Optional<AdminAccountEntity> rootAdmin = adminDao.findByUsername("admin");
        assertTrue(rootAdmin.isPresent());
        assertEquals("admin_root_001", rootAdmin.get().getAdminId());
        assertNotNull(rootAdmin.get().getSalt());

        // Insert new admin
        String newAdminId = UUID.randomUUID().toString();
        AdminAccountEntity newAdmin = new AdminAccountEntity(
                newAdminId,
                "moderator_security",
                "sha256_mock_hash",
                "salt_mock_123",
                null
        );
        adminDao.insertAdmin(newAdmin);

        Optional<AdminAccountEntity> found = adminDao.findByUsername("moderator_security");
        assertTrue(found.isPresent());
        assertEquals(newAdminId, found.get().getAdminId());

        // Update last login
        String loginTimestamp = Instant.now().toString();
        adminDao.updateLastLogin(newAdminId, loginTimestamp);

        AdminAccountEntity loggedIn = adminDao.findById(newAdminId).orElseThrow();
        assertEquals(loginTimestamp, loggedIn.getLastLogin());
    }
}
