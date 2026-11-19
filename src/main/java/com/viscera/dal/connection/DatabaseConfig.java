package com.viscera.dal.connection;

import java.util.Objects;

/**
 * Configuration holder for SQLite database connection and HikariCP connection pool settings.
 *
 * <p>Supports file-based production databases as well as isolated in-memory
 * databases for unit and integration testing.</p>
 */
public class DatabaseConfig {

    public static final String DEFAULT_DB_URL = "jdbc:sqlite:viscera.db";
    public static final int DEFAULT_MAX_POOL_SIZE = 10;
    public static final long DEFAULT_TIMEOUT_MS = 5000L;
    public static final int DEFAULT_BUSY_TIMEOUT_MS = 5000;

    private String dbUrl;
    private int maxPoolSize;
    private long timeoutMs;
    private int busyTimeoutMs;

    /**
     * Constructs a DatabaseConfig initialized with default production values.
     */
    public DatabaseConfig() {
        this(DEFAULT_DB_URL, DEFAULT_MAX_POOL_SIZE, DEFAULT_TIMEOUT_MS, DEFAULT_BUSY_TIMEOUT_MS);
    }

    /**
     * Constructs a DatabaseConfig with explicit configuration parameters.
     *
     * @param dbUrl JDBC connection string (e.g., jdbc:sqlite:viscera.db)
     * @param maxPoolSize maximum pooled connections
     * @param timeoutMs connection checkout timeout in milliseconds
     * @param busyTimeoutMs SQLite busy timeout pragma in milliseconds
     */
    public DatabaseConfig(String dbUrl, int maxPoolSize, long timeoutMs, int busyTimeoutMs) {
        this.dbUrl = Objects.requireNonNull(dbUrl, "dbUrl must not be null");
        this.maxPoolSize = Math.max(1, maxPoolSize);
        this.timeoutMs = Math.max(100L, timeoutMs);
        this.busyTimeoutMs = Math.max(0, busyTimeoutMs);
    }

    /**
     * Factory method producing an isolated in-memory configuration for fast unit testing.
     *
     * @return in-memory DatabaseConfig
     */
    public static DatabaseConfig inMemory() {
        return new DatabaseConfig("jdbc:sqlite:file:viscera_mem?mode=memory&cache=shared", 1, 5000L, 5000);
    }

    public String getDbUrl() {
        return dbUrl;
    }

    public void setDbUrl(String dbUrl) {
        this.dbUrl = Objects.requireNonNull(dbUrl, "dbUrl must not be null");
    }

    public int getMaxPoolSize() {
        return maxPoolSize;
    }

    public void setMaxPoolSize(int maxPoolSize) {
        this.maxPoolSize = Math.max(1, maxPoolSize);
    }

    public long getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(long timeoutMs) {
        this.timeoutMs = Math.max(100L, timeoutMs);
    }

    public int getBusyTimeoutMs() {
        return busyTimeoutMs;
    }

    public void setBusyTimeoutMs(int busyTimeoutMs) {
        this.busyTimeoutMs = Math.max(0, busyTimeoutMs);
    }

    public boolean isInMemory() {
        return dbUrl != null && dbUrl.contains("mode=memory");
    }

    @Override
    public String toString() {
        return "DatabaseConfig{" +
                "dbUrl='" + dbUrl + '\'' +
                ", maxPoolSize=" + maxPoolSize +
                ", timeoutMs=" + timeoutMs +
                ", busyTimeoutMs=" + busyTimeoutMs +
                '}';
    }
}
