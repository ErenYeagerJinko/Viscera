package com.viscera.service;

import com.viscera.api.dto.ProfileDto;
import com.viscera.api.dto.SettingsDto;
import com.viscera.dal.connection.ConnectionPool;
import com.viscera.dal.connection.DatabaseConfig;
import com.viscera.dal.dao.ProfileDaoJdbcImpl;
import com.viscera.dal.migration.DatabaseMigrator;
import com.viscera.exception.DatabaseException;
import com.viscera.exception.ProfileNotFoundException;
import com.viscera.exception.ValidationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("ProfileService Business Logic Tests (ANS-07)")
class ProfileServiceTest {

    private ProfileService profileService;

    @BeforeEach
    void setUp() throws DatabaseException {
        ConnectionPool.initialize(DatabaseConfig.inMemory());
        DatabaseMigrator migrator = new DatabaseMigrator(ConnectionPool.getDataSource());
        migrator.runMigrations();
        profileService = new ProfileServiceImpl(new ProfileDaoJdbcImpl(ConnectionPool.getDataSource()));
    }

    @AfterEach
    void tearDown() {
        ConnectionPool.closePool();
    }

    @Test
    @DisplayName("Successfully create profile with defaults")
    void testCreateProfileSuccess() throws ValidationException, DatabaseException, ProfileNotFoundException {
        ProfileDto created = profileService.createProfile("Infiltrator99");

        assertNotNull(created);
        assertNotNull(created.getPlayerId());
        assertEquals("Infiltrator99", created.getUsername());
        assertEquals(80, created.getVolume());
        assertEquals("{}", created.getKeyBindingsJson());
        assertFalse(created.isColorblindMode());
        assertFalse(created.isReducedMotion());

        ProfileDto retrieved = profileService.getProfile(created.getPlayerId());
        assertEquals(created.getPlayerId(), retrieved.getPlayerId());
        assertEquals(created.getUsername(), retrieved.getUsername());
    }

    @Test
    @DisplayName("Create profile rejects invalid or empty username")
    void testCreateProfileValidation() {
        assertThrows(ValidationException.class, () -> profileService.createProfile(null));
        assertThrows(ValidationException.class, () -> profileService.createProfile("   "));
        assertThrows(ValidationException.class, () -> profileService.createProfile("ab")); // too short
        assertThrows(ValidationException.class, () -> profileService.createProfile("a".repeat(31))); // too long
    }

    @Test
    @DisplayName("Create profile rejects duplicate username")
    void testCreateProfileDuplicateUsername() throws ValidationException, DatabaseException {
        profileService.createProfile("UniqueAgent");
        assertThrows(ValidationException.class, () -> profileService.createProfile("UniqueAgent"));
    }

    @Test
    @DisplayName("Get profile by non-existent ID throws ProfileNotFoundException")
    void testGetProfileNotFound() {
        assertThrows(ProfileNotFoundException.class, () -> profileService.getProfile("non-existent-id"));
        assertThrows(ValidationException.class, () -> profileService.getProfile(null));
        assertThrows(ValidationException.class, () -> profileService.getProfile(""));
    }

    @Test
    @DisplayName("Update settings successfully modifies player preferences")
    void testUpdateSettingsSuccess() throws ValidationException, DatabaseException, ProfileNotFoundException {
        ProfileDto created = profileService.createProfile("SettingsTester");

        SettingsDto newSettings = new SettingsDto(45, "{\"MOVE\":\"ARROW\"}", true, true);
        profileService.updateSettings(created.getPlayerId(), newSettings);

        ProfileDto updated = profileService.getProfile(created.getPlayerId());
        assertEquals(45, updated.getVolume());
        assertEquals("{\"MOVE\":\"ARROW\"}", updated.getKeyBindingsJson());
        assertTrue(updated.isColorblindMode());
        assertTrue(updated.isReducedMotion());
    }

    @Test
    @DisplayName("Update settings with invalid volume throws ValidationException")
    void testUpdateSettingsInvalidVolume() throws ValidationException, DatabaseException {
        ProfileDto created = profileService.createProfile("VolumeTester");

        assertThrows(ValidationException.class, () ->
                profileService.updateSettings(created.getPlayerId(), new SettingsDto(-5, "{}", false, false)));
        assertThrows(ValidationException.class, () ->
                profileService.updateSettings(created.getPlayerId(), new SettingsDto(105, "{}", false, false)));
        assertThrows(ValidationException.class, () ->
                profileService.updateSettings(created.getPlayerId(), null));
    }

    @Test
    @DisplayName("Delete profile cascades and removes player record")
    void testDeleteProfile() throws ValidationException, DatabaseException, ProfileNotFoundException {
        ProfileDto created = profileService.createProfile("DoomedAgent");
        profileService.deleteProfile(created.getPlayerId());

        assertThrows(ProfileNotFoundException.class, () -> profileService.getProfile(created.getPlayerId()));
    }

    @Test
    @DisplayName("Retrieve all profiles returns full list")
    void testGetAllProfiles() throws ValidationException, DatabaseException {
        profileService.createProfile("AgentA");
        profileService.createProfile("AgentB");
        profileService.createProfile("AgentC");

        List<ProfileDto> all = profileService.getAllProfiles();
        assertTrue(all.size() >= 3);
    }
}
