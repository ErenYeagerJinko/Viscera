package com.viscera.orm.config;

import com.viscera.dal.connection.ConnectionPool;
import com.viscera.exception.DatabaseException;
import com.viscera.orm.entity.AdminAccountEntity;
import com.viscera.orm.entity.ContentDefinitionEntity;
import com.viscera.orm.entity.FloorStatEntity;
import com.viscera.orm.entity.GameRunEntity;
import com.viscera.orm.entity.PlayerEntity;
import com.viscera.orm.entity.PossessionEntity;
import com.viscera.orm.entity.RunRelicEntity;
import com.viscera.orm.entity.SaveGameEntity;
import com.viscera.orm.entity.SettingEntity;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.cfg.AvailableSettings;

import javax.sql.DataSource;
import java.util.Objects;

/**
 * Bootstraps and coordinates the Hibernate 6 SessionFactory per GDD §8.6 and plan.md §2.2.2.
 *
 * <p>Integrates the SQLite {@code CommunityDialect} and attaches the shared
 * {@link ConnectionPool#getDataSource()} to guarantee that Hibernate and JDBC share
 * identical connection parameters and transaction boundaries without triggering
 * {@code SQLITE_BUSY} file lock contention.</p>
 */
public final class HibernateUtil {

    private static final String SQLITE_DIALECT = "org.hibernate.community.dialect.SQLiteDialect";

    private static SessionFactory sessionFactory;
    private static DataSource boundDataSource;

    private HibernateUtil() {
    }

    /**
     * Retrieves the global active Hibernate SessionFactory.
     * Initializes a new factory if none exists or if the backing DataSource has changed.
     *
     * @return active SessionFactory
     * @throws DatabaseException if metadata building or factory initialization fails
     */
    public static synchronized SessionFactory getSessionFactory() throws DatabaseException {
        return getSessionFactory(ConnectionPool.getDataSource());
    }

    /**
     * Retrieves or initializes a SessionFactory bound to the specified DataSource.
     *
     * @param dataSource connection provider
     * @return active SessionFactory
     * @throws DatabaseException if initialization fails
     */
    public static synchronized SessionFactory getSessionFactory(DataSource dataSource) throws DatabaseException {
        Objects.requireNonNull(dataSource, "dataSource must not be null");

        if (sessionFactory != null && !sessionFactory.isClosed() && boundDataSource == dataSource) {
            return sessionFactory;
        }

        if (sessionFactory != null && !sessionFactory.isClosed()) {
            shutdown();
        }

        try {
            StandardServiceRegistry registry = new StandardServiceRegistryBuilder()
                    .applySetting(AvailableSettings.JAKARTA_NON_JTA_DATASOURCE, dataSource)
                    .applySetting(AvailableSettings.DIALECT, SQLITE_DIALECT)
                    .applySetting(AvailableSettings.SHOW_SQL, false)
                    .applySetting(AvailableSettings.FORMAT_SQL, false)
                    .applySetting(AvailableSettings.HIGHLIGHT_SQL, false)
                    .applySetting(AvailableSettings.HBM2DDL_AUTO, "none")
                    .build();

            MetadataSources sources = new MetadataSources(registry)
                    .addAnnotatedClass(PlayerEntity.class)
                    .addAnnotatedClass(SettingEntity.class)
                    .addAnnotatedClass(GameRunEntity.class)
                    .addAnnotatedClass(FloorStatEntity.class)
                    .addAnnotatedClass(PossessionEntity.class)
                    .addAnnotatedClass(RunRelicEntity.class)
                    .addAnnotatedClass(SaveGameEntity.class)
                    .addAnnotatedClass(ContentDefinitionEntity.class)
                    .addAnnotatedClass(AdminAccountEntity.class);

            sessionFactory = sources.buildMetadata().buildSessionFactory();
            boundDataSource = dataSource;
            return sessionFactory;
        } catch (Exception e) {
            throw new DatabaseException("Failed to initialize Hibernate SessionFactory: " + e.getMessage(), e);
        }
    }

    /**
     * Opens a new Hibernate Session from the active SessionFactory.
     *
     * @return open Session
     * @throws DatabaseException if SessionFactory cannot be obtained
     */
    public static Session openSession() throws DatabaseException {
        return getSessionFactory().openSession();
    }

    /**
     * Closes the active SessionFactory and releases all cached resources.
     */
    public static synchronized void shutdown() {
        if (sessionFactory != null && !sessionFactory.isClosed()) {
            sessionFactory.close();
            sessionFactory = null;
            boundDataSource = null;
        }
    }

    /**
     * Resets the SessionFactory singleton state (useful for test isolation).
     */
    public static synchronized void reset() {
        shutdown();
    }
}
