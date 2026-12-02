package com.viscera.orm.repository;

import com.viscera.exception.DatabaseException;
import com.viscera.orm.config.JpaTransactionManager;
import com.viscera.orm.entity.SaveGameEntity;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Hibernate 6 ORM implementation of {@link SaveGameRepository}.
 */
public class HibernateSaveGameRepository implements SaveGameRepository {

    private final JpaTransactionManager txManager;

    public HibernateSaveGameRepository() {
        this(new JpaTransactionManager());
    }

    public HibernateSaveGameRepository(JpaTransactionManager txManager) {
        this.txManager = Objects.requireNonNull(txManager, "txManager must not be null");
    }

    @Override
    public void saveSnapshot(String playerId, byte[] snapshotData, int generatorVersion) throws DatabaseException {
        Objects.requireNonNull(playerId, "playerId must not be null");
        Objects.requireNonNull(snapshotData, "snapshotData must not be null");

        txManager.executeInTransaction(session -> {
            String updatedAt = Instant.now().toString();
            List<SaveGameEntity> existing = session.createQuery(
                            "FROM SaveGameEntity s WHERE s.playerId = :playerId",
                            SaveGameEntity.class)
                    .setParameter("playerId", playerId)
                    .getResultList();

            if (existing.isEmpty()) {
                SaveGameEntity entity = new SaveGameEntity(
                        UUID.randomUUID().toString(),
                        playerId,
                        snapshotData,
                        generatorVersion,
                        updatedAt
                );
                session.persist(entity);
            } else {
                SaveGameEntity entity = existing.get(0);
                entity.setSnapshotBytes(snapshotData);
                entity.setGeneratorVersion(generatorVersion);
                entity.setUpdatedAt(updatedAt);
            }
        });
    }

    @Override
    public Optional<byte[]> loadSnapshot(String playerId) throws DatabaseException {
        return findByPlayerId(playerId).map(SaveGameEntity::getSnapshotBytes);
    }

    @Override
    public Optional<SaveGameEntity> findByPlayerId(String playerId) throws DatabaseException {
        if (playerId == null) {
            return Optional.empty();
        }
        return txManager.executeInTransactionWithResult(session -> {
            List<SaveGameEntity> matches = session.createQuery(
                            "FROM SaveGameEntity s WHERE s.playerId = :playerId",
                            SaveGameEntity.class)
                    .setParameter("playerId", playerId)
                    .getResultList();
            return matches.isEmpty() ? Optional.empty() : Optional.of(matches.get(0));
        });
    }

    @Override
    public boolean hasActiveSave(String playerId) throws DatabaseException {
        if (playerId == null) {
            return false;
        }
        return txManager.executeInTransactionWithResult(session -> {
            Long count = session.createQuery(
                            "SELECT COUNT(s) FROM SaveGameEntity s WHERE s.playerId = :playerId",
                            Long.class)
                    .setParameter("playerId", playerId)
                    .getSingleResult();
            return count != null && count > 0;
        });
    }

    @Override
    public void deleteSnapshot(String playerId) throws DatabaseException {
        if (playerId == null) {
            return;
        }
        txManager.executeInTransaction(session ->
                session.createMutationQuery("DELETE FROM SaveGameEntity s WHERE s.playerId = :playerId")
                        .setParameter("playerId", playerId)
                        .executeUpdate());
    }
}
