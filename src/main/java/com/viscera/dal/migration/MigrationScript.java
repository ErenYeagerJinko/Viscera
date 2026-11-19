package com.viscera.dal.migration;

import java.util.Objects;

/**
 * Encapsulates a versioned SQL migration script for schema creation or data seeding.
 *
 * <p>Migrations are numbered sequentially (e.g. 1, 2) and executed in ascending order
 * by {@link DatabaseMigrator} per GDD §8.6 and plan.md §2.1.1.</p>
 */
public class MigrationScript implements Comparable<MigrationScript> {

    private final int version;
    private final String description;
    private final String sqlContent;

    /**
     * Constructs a new MigrationScript.
     *
     * @param version integer migration version (e.g. 1 for V001)
     * @param description human-readable summary of the migration
     * @param sqlContent raw SQL DDL/DML statements to execute
     */
    public MigrationScript(int version, String description, String sqlContent) {
        if (version < 1) {
            throw new IllegalArgumentException("Migration version must be positive: " + version);
        }
        this.version = version;
        this.description = Objects.requireNonNull(description, "description must not be null");
        this.sqlContent = Objects.requireNonNull(sqlContent, "sqlContent must not be null");
    }

    public int getVersion() {
        return version;
    }

    public String getDescription() {
        return description;
    }

    public String getSqlContent() {
        return sqlContent;
    }

    @Override
    public int compareTo(MigrationScript other) {
        return Integer.compare(this.version, other.version);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MigrationScript that = (MigrationScript) o;
        return version == that.version;
    }

    @Override
    public int hashCode() {
        return Objects.hash(version);
    }

    @Override
    public String toString() {
        return "MigrationScript{" +
                "version=" + version +
                ", description='" + description + '\'' +
                '}';
    }
}
