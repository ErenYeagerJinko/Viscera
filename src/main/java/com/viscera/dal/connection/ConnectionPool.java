package com.viscera.dal.connection;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.sqlite.SQLiteConfig;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Singleton connection pool managing active database connections via HikariCP.
 *
 * <p>Enforces required SQLite pragmas on every connection:
 * <ul>
 *     <li>{@code PRAGMA foreign_keys = ON;} (Relational integrity enforcement, GDD §8.6)</li>
 *     <li>{@code PRAGMA busy_timeout = 5000;} (Lock timeout preventing SQLITE_BUSY errors)</li>
 *     <li>{@code PRAGMA journal_mode = WAL;} (Write-Ahead Logging for concurrent readers)</li>
 * </ul>
 * </p>
 */
public final class ConnectionPool {

    private static HikariDataSource dataSource;
    private static DatabaseConfig activeConfig;

    private ConnectionPool() {
        // Utility singleton class
    }

    /**
     * Initializes or reconfigures the shared HikariCP connection pool with the specified configuration.
     *
     * @param config database connection settings
     */
    public static synchronized void initialize(DatabaseConfig config) {
        if (config == null) {
            config = new DatabaseConfig();
        }

        // Close any existing pool before re-initializing
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            dataSource = null;
        }

        HikariConfig hikariConfig = new HikariConfig();
        hikariConfig.setPoolName("VisceraHikariPool");
        hikariConfig.setJdbcUrl(config.getDbUrl());
        hikariConfig.setMaximumPoolSize(config.getMaxPoolSize());
        hikariConfig.setConnectionTimeout(config.getTimeoutMs());

        // Configure native SQLite pragmas via SQLiteConfig per GDD §8.6
        SQLiteConfig sqliteConfig = new SQLiteConfig();
        sqliteConfig.enforceForeignKeys(true);
        sqliteConfig.setBusyTimeout(config.getBusyTimeoutMs());

        if (!config.isInMemory()) {
            sqliteConfig.setJournalMode(SQLiteConfig.JournalMode.WAL);
            sqliteConfig.setSynchronous(SQLiteConfig.SynchronousMode.NORMAL);
        }

        hikariConfig.setDataSourceProperties(sqliteConfig.toProperties());

        dataSource = new HikariDataSource(hikariConfig);
        activeConfig = config;
    }

    /**
     * Retrieves the singleton HikariDataSource, initializing with default configuration if necessary.
     *
     * @return active HikariDataSource
     */
    public static synchronized HikariDataSource getDataSource() {
        if (dataSource == null || dataSource.isClosed()) {
            initialize(new DatabaseConfig());
        }
        return dataSource;
    }

    /**
     * Obtains an active connection from the pool.
     *
     * @return active JDBC connection
     * @throws SQLException if a database access error occurs
     */
    public static Connection getConnection() throws SQLException {
        return getDataSource().getConnection();
    }

    /**
     * Closes the active connection pool and releases all underlying resources.
     */
    public static synchronized void closePool() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            dataSource = null;
            activeConfig = null;
        }
    }

    /**
     * Checks if the pool is currently initialized and active.
     *
     * @return true if initialized and open, false otherwise
     */
    public static synchronized boolean isInitialized() {
        return dataSource != null && !dataSource.isClosed();
    }

    /**
     * Returns the currently active DatabaseConfig.
     *
     * @return active DatabaseConfig or null if uninitialized
     */
    public static synchronized DatabaseConfig getActiveConfig() {
        return activeConfig;
    }
}

