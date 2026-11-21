package com.viscera.orm.config;

import com.viscera.exception.DatabaseException;
import org.hibernate.HibernateException;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.jdbc.Work;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Transaction boundary coordinator enabling dual JDBC-ORM execution per GDD §8.6 and plan.md §2.2.2.
 *
 * <p>Wraps Hibernate transactions and supports {@code session.doWork()} bridging so that
 * complex raw JDBC queries share the exact same underlying SQLite database connection
 * and transaction scope as Hibernate entity persistence.</p>
 */
public class JpaTransactionManager {

    /**
     * Executes a transactional action producing no result.
     *
     * @param action transaction callback accepting the active Hibernate session
     * @throws DatabaseException if the transaction fails, rolling back all modifications
     */
    public void executeInTransaction(Consumer<Session> action) throws DatabaseException {
        Objects.requireNonNull(action, "action must not be null");
        executeInTransaction(session -> {
            action.accept(session);
            return null;
        });
    }

    /**
     * Executes a transactional function producing a result.
     *
     * @param action transaction callback accepting the active Hibernate session
     * @param <T> result type
     * @return callback evaluation result
     * @throws DatabaseException if the transaction fails, rolling back all modifications
     */
    public <T> T executeInTransaction(Function<Session, T> action) throws DatabaseException {
        Objects.requireNonNull(action, "action must not be null");

        Session session = null;
        Transaction tx = null;
        try {
            session = HibernateUtil.openSession();
            tx = session.beginTransaction();

            T result = action.apply(session);

            tx.commit();
            return result;
        } catch (Exception e) {
            if (tx != null && tx.isActive()) {
                try {
                    tx.rollback();
                } catch (Exception rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
            }
            if (e instanceof DatabaseException de) {
                throw de;
            }
            throw new DatabaseException("Transaction execution failed: " + e.getMessage(), e);
        } finally {
            if (session != null && session.isOpen()) {
                try {
                    session.close();
                } catch (HibernateException ignored) {
                }
            }
        }
    }

    /**
     * Executes raw JDBC operations within a Hibernate-managed transaction via {@code session.doWork()}.
     *
     * <p>Guarantees that raw SQL statements execute on the exact same underlying SQLite connection
     * and within the exact same atomic transaction boundary as preceding or following JPA operations.</p>
     *
     * @param work JDBC work delegate
     * @throws DatabaseException if the operation fails and rolls back
     */
    public void executeWorkInTransaction(Work work) throws DatabaseException {
        Objects.requireNonNull(work, "work must not be null");
        executeInTransaction(session -> {
            session.doWork(work);
            return null;
        });
    }
}
