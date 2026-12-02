package com.viscera.orm.repository;

import com.viscera.exception.DatabaseException;
import com.viscera.orm.config.JpaTransactionManager;
import com.viscera.orm.entity.ContentDefinitionEntity;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Hibernate 6 ORM implementation of {@link ContentDefinitionRepository}.
 */
public class HibernateContentDefinitionRepository implements ContentDefinitionRepository {

    private final JpaTransactionManager txManager;

    public HibernateContentDefinitionRepository() {
        this(new JpaTransactionManager());
    }

    public HibernateContentDefinitionRepository(JpaTransactionManager txManager) {
        this.txManager = Objects.requireNonNull(txManager, "txManager must not be null");
    }

    @Override
    public List<ContentDefinitionEntity> getAllContent() throws DatabaseException {
        return txManager.executeInTransactionWithResult(session ->
                session.createQuery(
                                "FROM ContentDefinitionEntity c ORDER BY c.entityType, c.name",
                                ContentDefinitionEntity.class)
                        .getResultList());
    }

    @Override
    public Optional<ContentDefinitionEntity> findById(String contentId) throws DatabaseException {
        if (contentId == null) {
            return Optional.empty();
        }
        return txManager.executeInTransactionWithResult(session ->
                Optional.ofNullable(session.find(ContentDefinitionEntity.class, contentId)));
    }

    @Override
    public Optional<ContentDefinitionEntity> findByName(String name) throws DatabaseException {
        if (name == null) {
            return Optional.empty();
        }
        return txManager.executeInTransactionWithResult(session -> {
            List<ContentDefinitionEntity> matches = session.createQuery(
                            "FROM ContentDefinitionEntity c WHERE c.name = :name",
                            ContentDefinitionEntity.class)
                    .setParameter("name", name)
                    .getResultList();
            return matches.isEmpty() ? Optional.empty() : Optional.of(matches.get(0));
        });
    }

    @Override
    public void insertContent(ContentDefinitionEntity content) throws DatabaseException {
        Objects.requireNonNull(content, "content must not be null");
        txManager.executeInTransaction(session -> session.persist(content));
    }

    @Override
    public void updateContent(ContentDefinitionEntity content) throws DatabaseException {
        Objects.requireNonNull(content, "content must not be null");
        boolean updated = txManager.executeInTransactionWithResult(session -> {
            ContentDefinitionEntity existing = session.find(ContentDefinitionEntity.class, content.getContentId());
            if (existing == null) {
                return false;
            }
            existing.setBaseHp(content.getBaseHp());
            existing.setCooldown(content.getCooldown());
            existing.setAccuracy(content.getAccuracy());
            existing.setCost(content.getCost());
            return true;
        });
        if (!updated) {
            throw new DatabaseException("No content definition found to update for ID: " + content.getContentId());
        }
    }
}
