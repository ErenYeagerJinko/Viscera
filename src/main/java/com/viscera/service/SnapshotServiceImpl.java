package com.viscera.service;

import com.viscera.dal.dao.SaveGameDao;
import com.viscera.dal.dao.SaveGameDaoJdbcImpl;
import com.viscera.exception.DatabaseException;
import com.viscera.exception.ValidationException;

import java.util.Objects;
import java.util.Optional;

/**
 * Standard implementation of {@link SnapshotService} delegating to {@link SaveGameDao}
 * per GDD §8.6 and plan.md §2.4.4.
 */
public class SnapshotServiceImpl implements SnapshotService {

    private final SaveGameService saveGameService;

    /**
     * Default constructor initializing with default {@link SaveGameServiceImpl}.
     */
    public SnapshotServiceImpl() {
        this(new SaveGameServiceImpl());
    }

    /**
     * Dependency injection constructor accepting a SaveGameService.
     *
     * @param saveGameService service instance for save operations
     */
    public SnapshotServiceImpl(SaveGameService saveGameService) {
        this.saveGameService = Objects.requireNonNull(saveGameService, "saveGameService must not be null");
    }

    /**
     * Dependency injection constructor accepting a SaveGameDao.
     *
     * @param saveGameDao DAO instance for save operations
     */
    public SnapshotServiceImpl(SaveGameDao saveGameDao) {
        this(new SaveGameServiceImpl(saveGameDao));
    }

    @Override
    public void saveGame(String playerId, byte[] snapshotData, int version) throws ValidationException, DatabaseException {
        saveGameService.saveGame(playerId, snapshotData, version);
    }

    @Override
    public Optional<byte[]> loadGame(String playerId) throws ValidationException, DatabaseException {
        return saveGameService.loadGame(playerId);
    }

    @Override
    public boolean hasActiveSave(String playerId) throws ValidationException, DatabaseException {
        return saveGameService.hasActiveSave(playerId);
    }

    @Override
    public void deleteSave(String playerId) throws ValidationException, DatabaseException {
        saveGameService.deleteSave(playerId);
    }
}
