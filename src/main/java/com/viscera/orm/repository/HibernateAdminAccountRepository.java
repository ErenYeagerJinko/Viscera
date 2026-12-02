package com.viscera.orm.repository;

import com.viscera.exception.DatabaseException;
import com.viscera.orm.config.JpaTransactionManager;
import com.viscera.orm.entity.AdminAccountEntity;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Hibernate 6 ORM implementation of {@link AdminAccountRepository}.
 */
public class HibernateAdminAccountRepository implements AdminAccountRepository {

    private final JpaTransactionManager txManager;

    public HibernateAdminAccountRepository() {
        this(new JpaTransactionManager());
    }

    public HibernateAdminAccountRepository(JpaTransactionManager txManager) {
        this.txManager = Objects.requireNonNull(txManager, "txManager must not be null");
    }

    @Override
    public Optional<AdminAccountEntity> findByUsername(String username) throws DatabaseException {
        if (username == null) {
            return Optional.empty();
        }
        return txManager.executeInTransactionWithResult(session -> {
            List<AdminAccountEntity> matches = session.createQuery(
                            "FROM AdminAccountEntity a WHERE a.username = :username",
                            AdminAccountEntity.class)
                    .setParameter("username", username)
                    .getResultList();
            return matches.isEmpty() ? Optional.empty() : Optional.of(matches.get(0));
        });
    }

    @Override
    public Optional<AdminAccountEntity> findById(String adminId) throws DatabaseException {
        if (adminId == null) {
            return Optional.empty();
        }
        return txManager.executeInTransactionWithResult(session ->
                Optional.ofNullable(session.find(AdminAccountEntity.class, adminId)));
    }

    @Override
    public void insertAdmin(AdminAccountEntity admin) throws DatabaseException {
        Objects.requireNonNull(admin, "admin must not be null");
        txManager.executeInTransaction(session -> session.persist(admin));
    }

    @Override
    public void updateLastLogin(String adminId, String lastLogin) throws DatabaseException {
        boolean updated = txManager.executeInTransactionWithResult(session -> {
            AdminAccountEntity entity = session.find(AdminAccountEntity.class, adminId);
            if (entity == null) {
                return false;
            }
            entity.setLastLogin(lastLogin);
            return true;
        });
        if (!updated) {
            throw new DatabaseException("No administrator account found to update for ID: " + adminId);
        }
    }
}
