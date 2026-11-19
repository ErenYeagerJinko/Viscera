package com.viscera.dal.migration;

import com.viscera.dal.connection.ConnectionPool;
import com.viscera.exception.DatabaseException;

import javax.sql.DataSource;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Transactional SQL migration engine responsible for initializing and updating the SQLite database schema.
 *
 * <p>Compliant with GDD §8.6 and plan.md §2.1.1:
 * <ul>
 *     <li>Executes versioned scripts sequentially inside atomic transactions with automatic rollback.</li>
 *     <li>Tracks applied migration versions in the {@code schema_version} table.</li>
 *     <li>Guarantees idempotency (re-running migrations skips already applied scripts).</li>
 * </ul>
 * </p>
 */
public class DatabaseMigrator {

    private static final Pattern MIGRATION_FILE_PATTERN = Pattern.compile("^V(\\d+)__(.+)\\.sql$");
    private static final List<String> BUNDLED_SCRIPTS = Collections.unmodifiableList(Arrays.asList(
            "db/migration/V001__init_schema.sql",
            "db/migration/V002__seed_content.sql"
    ));

    private final DataSource dataSource;
    private final List<MigrationScript> customScripts;

    /**
     * Constructs a DatabaseMigrator using the global shared ConnectionPool DataSource.
     */
    public DatabaseMigrator() {
        this(ConnectionPool.getDataSource());
    }

    /**
     * Constructs a DatabaseMigrator with a custom DataSource (e.g. for in-memory testing).
     *
     * @param dataSource the connection provider
     */
    public DatabaseMigrator(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
        this.customScripts = new ArrayList<>();
    }

    /**
     * Registers a custom programmatic migration script (useful for test isolation).
     *
     * @param script custom migration script
     */
    public void registerScript(MigrationScript script) {
        if (script != null) {
            this.customScripts.add(script);
        }
    }

    /**
     * Executes all pending database migrations in sequential order.
     *
     * @throws DatabaseException if connection fails or any migration script fails execution
     */
    public synchronized void runMigrations() throws DatabaseException {
        try (Connection conn = dataSource.getConnection()) {
            ensureSchemaVersionTable(conn);

            Set<Integer> appliedVersions = getAppliedVersions(conn);
            List<MigrationScript> allScripts = loadAllScripts();
            Collections.sort(allScripts);

            for (MigrationScript script : allScripts) {
                if (!appliedVersions.contains(script.getVersion())) {
                    applyMigration(conn, script);
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to run database migrations: " + e.getMessage(), e);
        }
    }

    /**
     * Returns the highest applied schema version, or 0 if no migrations have been applied.
     *
     * @return latest applied version
     * @throws DatabaseException if an error occurs querying schema_version
     */
    public synchronized int getLatestAppliedVersion() throws DatabaseException {
        try (Connection conn = dataSource.getConnection()) {
            ensureSchemaVersionTable(conn);
            String sql = "SELECT MAX(version) FROM schema_version;";
            try (Statement stmt = conn.createStatement()) {
                try (ResultSet rs = stmt.executeQuery(sql)) {
                    if (rs.next()) {
                        return rs.getInt(1);
                    }
                }
            }
            return 0;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query latest schema version: " + e.getMessage(), e);
        }
    }

    private void ensureSchemaVersionTable(Connection conn) throws SQLException {
        String ddl = "CREATE TABLE IF NOT EXISTS schema_version (" +
                "version INTEGER PRIMARY KEY, " +
                "description TEXT NOT NULL, " +
                "applied_at TEXT NOT NULL" +
                ");";
        try (Statement stmt = conn.createStatement()) {
            stmt.execute(ddl);
        }
    }

    private Set<Integer> getAppliedVersions(Connection conn) throws SQLException {
        Set<Integer> versions = new HashSet<>();
        String sql = "SELECT version FROM schema_version;";
        try (Statement stmt = conn.createStatement()) {
            try (ResultSet rs = stmt.executeQuery(sql)) {
                while (rs.next()) {
                    versions.add(rs.getInt("version"));
                }
            }
        }
        return versions;
    }

    private void applyMigration(Connection conn, MigrationScript script) throws DatabaseException, SQLException {
        boolean originalAutoCommit = conn.getAutoCommit();
        try {
            conn.setAutoCommit(false);

            // Execute migration statements
            List<String> statements = parseStatements(script.getSqlContent());
            try (Statement stmt = conn.createStatement()) {
                for (String sql : statements) {
                    if (!sql.trim().isEmpty()) {
                        stmt.execute(sql);
                    }
                }
            }

            // Record applied version in schema_version table
            String recordSql = "INSERT INTO schema_version (version, description, applied_at) VALUES (?, ?, ?);";
            try (PreparedStatement pstmt = conn.prepareStatement(recordSql)) {
                pstmt.setInt(1, script.getVersion());
                pstmt.setString(2, script.getDescription());
                pstmt.setString(3, Instant.now().toString());
                pstmt.executeUpdate();
            }

            conn.commit();
        } catch (SQLException e) {
            conn.rollback();
            throw new DatabaseException("Error applying migration V" + script.getVersion() +
                    " (" + script.getDescription() + "): " + e.getMessage(), e);
        } finally {
            conn.setAutoCommit(originalAutoCommit);
        }
    }

    private List<MigrationScript> loadAllScripts() throws DatabaseException {
        List<MigrationScript> scripts = new ArrayList<>(customScripts);

        for (String resourcePath : BUNDLED_SCRIPTS) {
            scripts.add(loadClasspathScript(resourcePath));
        }

        return scripts;
    }

    private MigrationScript loadClasspathScript(String resourcePath) throws DatabaseException {
        String filename = resourcePath.substring(resourcePath.lastIndexOf('/') + 1);
        Matcher matcher = MIGRATION_FILE_PATTERN.matcher(filename);
        if (!matcher.matches()) {
            throw new DatabaseException("Invalid migration script filename: " + filename);
        }

        int version = Integer.parseInt(matcher.group(1));
        String description = matcher.group(2).replace('_', ' ');

        try (InputStream is = getClass().getClassLoader().getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new DatabaseException("Migration script not found on classpath: " + resourcePath);
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append('\n');
                }
                return new MigrationScript(version, description, sb.toString());
            }
        } catch (IOException e) {
            throw new DatabaseException("Failed to read migration script " + resourcePath + ": " + e.getMessage(), e);
        }
    }

    private List<String> parseStatements(String sqlScript) {
        List<String> statements = new ArrayList<>();
        StringBuilder cleanSql = new StringBuilder();

        // Strip single-line comments
        for (String line : sqlScript.split("\\r?\\n")) {
            String trimmed = line.trim();
            if (!trimmed.startsWith("--")) {
                cleanSql.append(line).append('\n');
            }
        }

        // Split by semicolon
        for (String raw : cleanSql.toString().split(";")) {
            String stmt = raw.trim();
            if (!stmt.isEmpty()) {
                statements.add(stmt + ";");
            }
        }

        return statements;
    }
}
