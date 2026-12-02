package com.viscera.orm.repository;

import com.viscera.dal.dao.AdminDao;
import com.viscera.dal.dao.AdminDaoJdbcImpl;
import com.viscera.dal.dao.ContentDao;
import com.viscera.dal.dao.ContentDaoJdbcImpl;
import com.viscera.dal.dao.ProfileDao;
import com.viscera.dal.dao.ProfileDaoJdbcImpl;
import com.viscera.dal.dao.RunDao;
import com.viscera.dal.dao.RunDaoJdbcImpl;
import com.viscera.dal.dao.SaveGameDao;
import com.viscera.dal.dao.SaveGameDaoJdbcImpl;
import com.viscera.exception.DatabaseException;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.Objects;

/**
 * Creates resilient DAO proxies that delegate to a primary persistence backend
 * and automatically fall back to a secondary backend if the primary throws.
 *
 * <p>By default, JDBC DAOs serve as primary and Hibernate 6 ORM repositories serve
 * as the fallback. Set {@code -Dviscera.persistence=orm} to invert the order and
 * use Hibernate ORM as primary with JDBC fallback.</p>
 */
public final class FallbackDaoSupport {

    private static final String MODE_PROPERTY = "viscera.persistence";

    private FallbackDaoSupport() {
    }

    /**
     * Wraps a primary and fallback implementation behind the given DAO interface.
     *
     * @param daoInterface interface class implemented by both backends
     * @param primary      primary DAO implementation
     * @param fallback     fallback DAO implementation invoked if primary fails
     * @param <T>          DAO interface type
     * @return proxy implementing {@code daoInterface}
     */
    @SuppressWarnings("unchecked")
    public static <T> T wrap(Class<T> daoInterface, T primary, T fallback) {
        Objects.requireNonNull(daoInterface, "daoInterface must not be null");
        Objects.requireNonNull(primary, "primary must not be null");
        Objects.requireNonNull(fallback, "fallback must not be null");

        return (T) Proxy.newProxyInstance(
                daoInterface.getClassLoader(),
                new Class<?>[]{daoInterface},
                (proxy, method, args) -> {
                    if (method.getDeclaringClass() == Object.class) {
                        return method.invoke(primary, args);
                    }
                    try {
                        return method.invoke(primary, args);
                    } catch (InvocationTargetException primaryEx) {
                        Throwable cause = primaryEx.getTargetException();
                        if (!(cause instanceof DatabaseException || cause instanceof RuntimeException)) {
                            throw cause;
                        }
                        try {
                            return method.invoke(fallback, args);
                        } catch (InvocationTargetException fallbackEx) {
                            Throwable fallbackCause = fallbackEx.getTargetException();
                            fallbackCause.addSuppressed(cause);
                            throw fallbackCause;
                        }
                    }
                }
        );
    }

    public static ProfileDao createProfileDao() {
        return selectOrder(ProfileDao.class, new ProfileDaoJdbcImpl(), new HibernatePlayerRepository());
    }

    public static RunDao createRunDao() {
        return selectOrder(RunDao.class, new RunDaoJdbcImpl(), new HibernateGameRunRepository());
    }

    public static SaveGameDao createSaveGameDao() {
        return selectOrder(SaveGameDao.class, new SaveGameDaoJdbcImpl(), new HibernateSaveGameRepository());
    }

    public static AdminDao createAdminDao() {
        return selectOrder(AdminDao.class, new AdminDaoJdbcImpl(), new HibernateAdminAccountRepository());
    }

    public static ContentDao createContentDao() {
        return selectOrder(ContentDao.class, new ContentDaoJdbcImpl(), new HibernateContentDefinitionRepository());
    }

    private static <T> T selectOrder(Class<T> iface, T jdbc, T orm) {
        boolean ormPrimary = "orm".equalsIgnoreCase(System.getProperty(MODE_PROPERTY));
        return ormPrimary ? wrap(iface, orm, jdbc) : wrap(iface, jdbc, orm);
    }
}
