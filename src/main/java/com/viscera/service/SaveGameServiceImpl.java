package com.viscera.service;

import com.viscera.dal.dao.SaveGameDao;
import com.viscera.dal.dao.SaveGameDaoJdbcImpl;
import com.viscera.exception.DatabaseException;
import com.viscera.exception.ValidationException;

import java.util.Objects;
import java.util.Optional;

/**
 * Standard implementation of {@link SaveGameService} delegating to {@link SaveGameDao}
 * with validation and error translation per GDD §8.6 and plan.md §2.4.4.
 */
public class SaveGameServiceImpl implements SaveGameService {

    private final SaveGameDao saveGameDao;

    /**
     * Default constructor initializing with default JDBC DAO implementation.
     */
    public SaveGameServiceImpl() {
        this(new SaveGameDaoJdbcImpl());
    }

    /**
     * Dependency injection constructor for testing with mock or alternate DAOs.
     *
     * @param saveGameDao DAO instance for save game operations
     */
    public SaveGameServiceImpl(SaveGameDao saveGameDao) {
        this.saveGameDao = Objects.requireNonNull(saveGameDao, "saveGameDao must not be null");
    }

    @Override
    public void saveGame(String playerId, byte[] snapshotData, int version) throws ValidationException, DatabaseException {
        validatePlayerId(playerId);
        if (snapshotData == null || snapshotData.length == 0) {
            throw new ValidationException("Snapshot data cannot be null or empty");
        }
        if (version <= 0) {
            throw new ValidationException("Version must be greater than zero");
        }
        saveGameDao.saveSnapshot(playerId.trim(), snapshotData, version);
    }

    @Override
    public Optional<byte[]> loadGame(String playerId) throws ValidationException, DatabaseException {
        validatePlayerId(playerId);
        return saveGameDao.loadSnapshot(playerId.trim());
    }

    @Override
    public boolean hasActiveSave(String playerId) throws ValidationException, DatabaseException {
        validatePlayerId(playerId);
        return saveGameDao.hasActiveSave(playerId.trim());
    }

    @Override
    public void deleteSave(String playerId) throws ValidationException, DatabaseException {
        validatePlayerId(playerId);
        saveGameDao.deleteSnapshot(playerId.trim());
    }

    private void validatePlayerId(String playerId) throws ValidationException {
        if (playerId == null || playerId.trim().isEmpty()) {
            throw new ValidationException("Player ID cannot be null or empty");
        }
    }
}
