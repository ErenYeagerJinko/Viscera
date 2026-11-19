package com.viscera.dal.migration;

import com.viscera.dal.connection.ConnectionPool;
import com.viscera.dal.connection.DatabaseConfig;
import com.viscera.exception.DatabaseException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Database Migration Engine Tests (ANS-02)")
class DatabaseMigratorTest {

    @BeforeEach
    void setUp() {
        ConnectionPool.initialize(DatabaseConfig.inMemory());
    }

    @AfterEach
    void tearDown() {
        ConnectionPool.closePool();
    }

    @Test
    @DisplayName("Executes V001 and V002 sequentially on a fresh database")
    void testRunMigrationsOnFreshDatabase() throws DatabaseException, SQLException {
        DatabaseMigrator migrator = new DatabaseMigrator(ConnectionPool.getDataSource());

        assertEquals(0, migrator.getLatestAppliedVersion());

        // Run migrations
        migrator.runMigrations();

        // Verify version 2 reached
        assertEquals(2, migrator.getLatestAppliedVersion());

        try (Connection conn = ConnectionPool.getConnection()) {
            try (Statement stmt = conn.createStatement()) {

                // Verify all 10 tables exist
                String[] requiredTables = {
                        "schema_version", "player", "setting", "game_run",
                        "floor_stat", "possession", "run_relic", "save_game",
                        "content_definition", "admin_account"
                };

                for (String table : requiredTables) {
                    try (ResultSet rs = stmt.executeQuery("SELECT count(*) FROM " + table + ";")) {
                        assertTrue(rs.next(), "Table " + table + " must exist and be queryable");
                    }
                }

                // Verify seed content (4 hosts, 4 enemies, 6 relics = 14 content rows)
                try (ResultSet rs = stmt.executeQuery("SELECT count(*) FROM content_definition;")) {
                    assertTrue(rs.next());
                    assertEquals(14, rs.getInt(1), "Expected 14 seeded content definition rows");
                }

                // Verify admin account bootstrap
                try (ResultSet rs = stmt.executeQuery("SELECT username FROM admin_account WHERE username = 'admin';")) {
                    assertTrue(rs.next());
                    assertEquals("admin", rs.getString("username"));
                }
            }
        }
    }

    @Test
    @DisplayName("Migrations are idempotent when run repeatedly")
    void testMigrationsAreIdempotent() throws DatabaseException {
        DatabaseMigrator migrator = new DatabaseMigrator(ConnectionPool.getDataSource());

        migrator.runMigrations();
        assertEquals(2, migrator.getLatestAppliedVersion());

        // Second run must be a no-op
        migrator.runMigrations();
        assertEquals(2, migrator.getLatestAppliedVersion());
    }

    @Test
    @DisplayName("Failed migration rolls back transaction and does not record version")
    void testFailedMigrationRollsBack() throws DatabaseException {
        DatabaseMigrator migrator = new DatabaseMigrator(ConnectionPool.getDataSource());

        // Register a bad custom script as version 3
        MigrationScript faultyScript = new MigrationScript(
                3,
                "faulty script",
                "CREATE TABLE valid_table (id INT); INVALID SQL SYNTAX HERE;"
        );
        migrator.registerScript(faultyScript);

        assertThrows(DatabaseException.class, migrator::runMigrations);

        // V001 and V002 succeeded, but V003 must not be recorded
        assertEquals(2, migrator.getLatestAppliedVersion());
    }
}
