package com.viscera.orm.repository;

import com.viscera.dal.dto.PlayerDto;
import com.viscera.exception.DatabaseException;
import com.viscera.orm.config.JpaTransactionManager;
import com.viscera.orm.entity.PlayerEntity;
import com.viscera.orm.entity.SettingEntity;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Hibernate 6 ORM implementation of {@link PlayerRepository}.
 *
 * <p>Persists {@link PlayerEntity} and {@link SettingEntity} together using JPA
 * {@code @OneToOne} cascading within {@link JpaTransactionManager} boundaries.</p>
 */
public class HibernatePlayerRepository implements PlayerRepository {

    private final JpaTransactionManager txManager;

    public HibernatePlayerRepository() {
        this(new JpaTransactionManager());
    }

    public HibernatePlayerRepository(JpaTransactionManager txManager) {
        this.txManager = Objects.requireNonNull(txManager, "txManager must not be null");
    }

    @Override
    public Optional<PlayerDto> findById(String playerId) throws DatabaseException {
        if (playerId == null) {
            return Optional.empty();
        }
        return txManager.executeInTransactionWithResult(session -> {
            List<PlayerEntity> matches = session.createQuery(
                            "SELECT p FROM PlayerEntity p LEFT JOIN FETCH p.settings WHERE p.playerId = :id",
                            PlayerEntity.class)
                    .setParameter("id", playerId)
                    .getResultList();
            return matches.isEmpty() ? Optional.empty() : Optional.of(toDto(matches.get(0)));
        });
    }

    @Override
    public Optional<PlayerDto> findByUsername(String username) throws DatabaseException {
        if (username == null) {
            return Optional.empty();
        }
        return txManager.executeInTransactionWithResult(session -> {
            List<PlayerEntity> matches = session.createQuery(
                            "SELECT p FROM PlayerEntity p LEFT JOIN FETCH p.settings WHERE p.username = :username",
                            PlayerEntity.class)
                    .setParameter("username", username)
                    .getResultList();
            return matches.isEmpty() ? Optional.empty() : Optional.of(toDto(matches.get(0)));
        });
    }

    @Override
    public List<PlayerDto> findAll() throws DatabaseException {
        return txManager.executeInTransactionWithResult(session ->
                session.createQuery(
                                "SELECT p FROM PlayerEntity p LEFT JOIN FETCH p.settings ORDER BY p.createdAt DESC",
                                PlayerEntity.class)
                        .getResultList()
                        .stream()
                        .map(this::toDto)
                        .toList());
    }

    @Override
    public void insert(PlayerDto player) throws DatabaseException {
        Objects.requireNonNull(player, "player must not be null");
        txManager.executeInTransaction(session -> {
            PlayerEntity entity = new PlayerEntity(
                    player.getPlayerId(),
                    player.getUsername(),
                    player.getCreatedAt()
            );
            SettingEntity settings = new SettingEntity(entity);
            settings.setVolume(player.getVolume());
            settings.setKeyBindingsJson(player.getKeyBindingsJson());
            settings.setColorblindMode(player.isColorblindMode());
            settings.setReducedMotion(player.isReducedMotion());
            entity.setSettings(settings);
            session.persist(entity);
        });
    }

    @Override
    public void update(PlayerDto player) throws DatabaseException {
        Objects.requireNonNull(player, "player must not be null");
        boolean updated = txManager.executeInTransactionWithResult(session -> {
            PlayerEntity entity = session.find(PlayerEntity.class, player.getPlayerId());
            if (entity == null) {
                return false;
            }
            entity.setUsername(player.getUsername());
            SettingEntity settings = entity.getSettings();
            if (settings == null) {
                settings = new SettingEntity(entity);
                entity.setSettings(settings);
            }
            settings.setVolume(player.getVolume());
            settings.setKeyBindingsJson(player.getKeyBindingsJson());
            settings.setColorblindMode(player.isColorblindMode());
            settings.setReducedMotion(player.isReducedMotion());
            return true;
        });
        if (!updated) {
            throw new DatabaseException("No player profile found to update for ID: " + player.getPlayerId());
        }
    }

    @Override
    public void delete(String playerId) throws DatabaseException {
        Objects.requireNonNull(playerId, "playerId must not be null");
        txManager.executeInTransaction(session -> {
            PlayerEntity entity = session.find(PlayerEntity.class, playerId);
            if (entity != null) {
                session.remove(entity);
            }
        });
    }

    private PlayerDto toDto(PlayerEntity entity) {
        SettingEntity settings = entity.getSettings();
        if (settings == null) {
            return new PlayerDto(entity.getPlayerId(), entity.getUsername(), entity.getCreatedAt());
        }
        return new PlayerDto(
                entity.getPlayerId(),
                entity.getUsername(),
                entity.getCreatedAt(),
                settings.getVolume(),
                settings.getKeyBindingsJson(),
                settings.isColorblindMode(),
                settings.isReducedMotion()
        );
    }
}
