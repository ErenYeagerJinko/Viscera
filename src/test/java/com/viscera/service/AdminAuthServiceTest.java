package com.viscera.service;

import com.viscera.api.dto.ContentUpdateDto;
import com.viscera.dal.connection.ConnectionPool;
import com.viscera.dal.connection.DatabaseConfig;
import com.viscera.dal.dao.AdminDao;
import com.viscera.dal.dao.AdminDaoJdbcImpl;
import com.viscera.dal.dao.ContentDaoJdbcImpl;
import com.viscera.dal.migration.DatabaseMigrator;
import com.viscera.exception.AuthenticationException;
import com.viscera.exception.DatabaseException;
import com.viscera.exception.ResourceNotFoundException;
import com.viscera.exception.ValidationException;
import com.viscera.orm.entity.AdminAccountEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("AdminAuthService & AdminService Security Tests (ANS-07)")
class AdminAuthServiceTest {

    private AdminAuthService adminAuthService;
    private AdminService adminService;
    private AdminDao adminDao;

    @BeforeEach
    void setUp() throws DatabaseException {
        ConnectionPool.initialize(DatabaseConfig.inMemory());
        DatabaseMigrator migrator = new DatabaseMigrator(ConnectionPool.getDataSource());
        migrator.runMigrations();

        adminDao = new AdminDaoJdbcImpl(ConnectionPool.getDataSource());
        adminAuthService = new AdminAuthServiceImpl(adminDao);
        adminService = new AdminServiceImpl(adminDao, new ContentDaoJdbcImpl(ConnectionPool.getDataSource()));
    }

    @AfterEach
    void tearDown() {
        ConnectionPool.closePool();
    }

    @Test
    @DisplayName("Authenticate seeded default admin account")
    void testAuthenticateSeededAdmin() throws DatabaseException, ValidationException, AuthenticationException {
        // V002 seeds 'admin' with sha256('admin')
        assertTrue(adminAuthService.authenticate("admin", "admin"));

        Optional<AdminAccountEntity> admin = adminDao.findByUsername("admin");
        assertTrue(admin.isPresent());
        assertNotNull(admin.get().getLastLogin(), "Last login should be updated on successful auth");
    }

    @Test
    @DisplayName("Register new admin with salted password hash and authenticate")
    void testRegisterAndAuthenticateAdmin() throws DatabaseException, ValidationException, AuthenticationException {
        adminAuthService.registerAdmin("securityOfficer", "UltraSecurePass#2026");

        // Verify entity persisted with random salt and non-trivial hash
        Optional<AdminAccountEntity> officer = adminDao.findByUsername("securityOfficer");
        assertTrue(officer.isPresent());
        assertNotNull(officer.get().getSalt());
        assertNotNull(officer.get().getPasswordHash());
        assertNotEquals("UltraSecurePass#2026", officer.get().getPasswordHash());

        // Authenticate via AdminAuthService
        assertTrue(adminAuthService.authenticate("securityOfficer", "UltraSecurePass#2026"));

        // Authenticate via AdminService facade
        assertTrue(adminService.authenticate("securityOfficer", "UltraSecurePass#2026"));
    }

    @Test
    @DisplayName("Authentication with wrong password throws AuthenticationException")
    void testAuthenticateWrongPassword() {
        assertThrows(AuthenticationException.class, () ->
                adminAuthService.authenticate("admin", "wrongPassword"));
    }

    @Test
    @DisplayName("Authentication with non-existent username throws AuthenticationException")
    void testAuthenticateUnknownUser() {
        assertThrows(AuthenticationException.class, () ->
                adminAuthService.authenticate("ghostAdmin", "somePass"));
    }

    @Test
    @DisplayName("Authentication validation rejects null or empty credentials")
    void testAuthenticateValidation() {
        assertThrows(ValidationException.class, () -> adminAuthService.authenticate(null, "pass"));
        assertThrows(ValidationException.class, () -> adminAuthService.authenticate("admin", null));
        assertThrows(ValidationException.class, () -> adminAuthService.authenticate("  ", "pass"));
        assertThrows(ValidationException.class, () -> adminAuthService.authenticate("admin", ""));
    }

    @Test
    @DisplayName("Register admin rejects duplicate username or weak password")
    void testRegisterAdminValidation() {
        assertThrows(ValidationException.class, () -> adminAuthService.registerAdmin("admin", "newSecretPass"));
        assertThrows(ValidationException.class, () -> adminAuthService.registerAdmin(null, "secret"));
        assertThrows(ValidationException.class, () -> adminAuthService.registerAdmin("ad", "secret")); // too short
        assertThrows(ValidationException.class, () -> adminAuthService.registerAdmin("newAdmin", "123")); // password < 6 chars
    }

    @Test
    @DisplayName("AdminService delegates updateGameContent and purgeInvalidScore")
    void testAdminServiceDelegation() throws DatabaseException, ValidationException, ResourceNotFoundException {
        adminService.updateGameContent(new ContentUpdateDto("GUARD", 40, 5, 0.75, 0));
        assertEquals(40, adminService.getAllContent().stream()
                .filter(c -> "GUARD".equals(c.getName()))
                .findFirst().get().getBaseHp());

        assertDoesNotThrow(() -> adminService.purgeInvalidScore("dummy-run-id"));
        assertThrows(ValidationException.class, () -> adminService.purgeInvalidScore(null));
        assertThrows(ValidationException.class, () -> adminService.purgeInvalidScore("  "));
    }
}
