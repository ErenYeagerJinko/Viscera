package com.viscera.service;

import com.viscera.api.dto.ContentUpdateDto;
import com.viscera.dal.connection.ConnectionPool;
import com.viscera.dal.connection.DatabaseConfig;
import com.viscera.dal.dao.ContentDaoJdbcImpl;
import com.viscera.dal.migration.DatabaseMigrator;
import com.viscera.exception.DatabaseException;
import com.viscera.exception.ResourceNotFoundException;
import com.viscera.exception.ValidationException;
import com.viscera.orm.entity.ContentDefinitionEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("ContentService Business Logic Tests (ANS-07)")
class ContentServiceTest {

    private ContentService contentService;

    @BeforeEach
    void setUp() throws DatabaseException {
        ConnectionPool.initialize(DatabaseConfig.inMemory());
        DatabaseMigrator migrator = new DatabaseMigrator(ConnectionPool.getDataSource());
        migrator.runMigrations();
        contentService = new ContentServiceImpl(new ContentDaoJdbcImpl(ConnectionPool.getDataSource()));
    }

    @AfterEach
    void tearDown() {
        ConnectionPool.closePool();
    }

    @Test
    @DisplayName("Retrieve all content returns seeded definitions")
    void testGetAllContent() throws DatabaseException {
        List<ContentDefinitionEntity> all = contentService.getAllContent();
        assertNotNull(all);
        assertTrue(all.size() >= 14, "Expected seeded hosts, enemies, and relics");
    }

    @Test
    @DisplayName("Retrieve content by name case-insensitively")
    void testGetContentByName() throws DatabaseException, ValidationException {
        Optional<ContentDefinitionEntity> guard = contentService.getContentByName("guard");
        assertTrue(guard.isPresent());
        assertEquals("GUARD", guard.get().getName());
        assertEquals(30, guard.get().getBaseHp());

        assertThrows(ValidationException.class, () -> contentService.getContentByName(null));
        assertThrows(ValidationException.class, () -> contentService.getContentByName("   "));
    }

    @Test
    @DisplayName("Update content updates balance values successfully")
    void testUpdateContentSuccess() throws DatabaseException, ValidationException, ResourceNotFoundException {
        ContentUpdateDto update = new ContentUpdateDto("GUARD", 35, 4, 0.85, 10);
        contentService.updateContent(update);

        Optional<ContentDefinitionEntity> updated = contentService.getContentByName("GUARD");
        assertTrue(updated.isPresent());
        assertEquals(35, updated.get().getBaseHp());
        assertEquals(4, updated.get().getCooldown());
        assertEquals(0.85, updated.get().getAccuracy());
        assertEquals(10, updated.get().getCost());
    }

    @Test
    @DisplayName("Update content rejects negative values and invalid accuracy")
    void testUpdateContentValidation() {
        assertThrows(ValidationException.class, () -> contentService.updateContent(null));
        assertThrows(ValidationException.class, () -> contentService.updateContent(new ContentUpdateDto(null, 10, 1, 0.5, 0)));
        assertThrows(ValidationException.class, () -> contentService.updateContent(new ContentUpdateDto("GUARD", -1, 1, 0.5, 0)));
        assertThrows(ValidationException.class, () -> contentService.updateContent(new ContentUpdateDto("GUARD", 10, -1, 0.5, 0)));
        assertThrows(ValidationException.class, () -> contentService.updateContent(new ContentUpdateDto("GUARD", 10, 1, 1.5, 0)));
        assertThrows(ValidationException.class, () -> contentService.updateContent(new ContentUpdateDto("GUARD", 10, 1, -0.1, 0)));
        assertThrows(ValidationException.class, () -> contentService.updateContent(new ContentUpdateDto("GUARD", 10, 1, 0.5, -5)));
    }

    @Test
    @DisplayName("Update non-existent content throws ResourceNotFoundException")
    void testUpdateNonExistentContent() {
        ContentUpdateDto update = new ContentUpdateDto("NON_EXISTENT_CREATURE", 10, 1, 0.5, 0);
        assertThrows(ResourceNotFoundException.class, () -> contentService.updateContent(update));
    }
}
