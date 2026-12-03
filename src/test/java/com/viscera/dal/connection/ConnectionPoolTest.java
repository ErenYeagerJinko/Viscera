package com.viscera.dal.connection;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Database Connection & HikariCP Pool Tests (ANS-01)")
class ConnectionPoolTest {

    @AfterEach
    void tearDown() {
        ConnectionPool.closePool();
    }

    @Test
    @DisplayName("DatabaseConfig defaults and custom attributes")
    void testDatabaseConfig() {
        DatabaseConfig config = new DatabaseConfig();
        assertEquals(DatabaseConfig.defaultDbUrl(), config.getDbUrl());
        assertTrue(config.getDbUrl().endsWith("viscera.db"));
        assertEquals(DatabaseConfig.DEFAULT_MAX_POOL_SIZE, config.getMaxPoolSize());
        assertEquals(DatabaseConfig.DEFAULT_TIMEOUT_MS, config.getTimeoutMs());
        assertEquals(DatabaseConfig.DEFAULT_BUSY_TIMEOUT_MS, config.getBusyTimeoutMs());
        assertFalse(config.isInMemory());

        DatabaseConfig memConfig = DatabaseConfig.inMemory();
        assertTrue(memConfig.isInMemory());
        assertEquals(1, memConfig.getMaxPoolSize());

        config.setDbUrl("jdbc:sqlite:test.db");
        config.setMaxPoolSize(5);
        config.setTimeoutMs(3000L);
        config.setBusyTimeoutMs(2000);

        assertEquals("jdbc:sqlite:test.db", config.getDbUrl());
        assertEquals(5, config.getMaxPoolSize());
        assertEquals(3000L, config.getTimeoutMs());
        assertEquals(2000, config.getBusyTimeoutMs());
        assertNotNull(config.toString());
    }

    @Test
    @DisplayName("ConnectionPool initializes, serves connections, and enforces pragmas")
    void testConnectionPoolPragmas() throws SQLException {
        DatabaseConfig config = DatabaseConfig.inMemory();
        ConnectionPool.initialize(config);

        assertTrue(ConnectionPool.isInitialized());
        assertNotNull(ConnectionPool.getDataSource());
        assertEquals(config, ConnectionPool.getActiveConfig());

        try (Connection conn = ConnectionPool.getConnection();
             Statement stmt = conn.createStatement()) {

            assertNotNull(conn);
            assertFalse(conn.isClosed());

            // Verify foreign_keys pragma is enabled (1)
            try (ResultSet rs = stmt.executeQuery("PRAGMA foreign_keys;")) {
                assertTrue(rs.next());
                assertEquals(1, rs.getInt(1), "PRAGMA foreign_keys must be ON (1)");
            }

            // Verify busy_timeout pragma
            try (ResultSet rs = stmt.executeQuery("PRAGMA busy_timeout;")) {
                assertTrue(rs.next());
                assertEquals(5000, rs.getInt(1), "PRAGMA busy_timeout must be 5000");
            }
        }

        ConnectionPool.closePool();
        assertFalse(ConnectionPool.isInitialized());
    }
}
