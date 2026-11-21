package com.viscera.dal.dao;

import com.viscera.exception.DatabaseException;
import com.viscera.orm.entity.SaveGameEntity;

import java.util.Optional;

/**
 * Data Access Object interface for binary save-game snapshots per GDD §8.6 and plan.md §2.1.3.
 */
public interface SaveGameDao {

    /**
     * Saves or replaces a player's binary game run snapshot.
     *
     * @param playerId associated player profile identifier
     * @param snapshotData serialized binary snapshot byte array
     * @param generatorVersion world generator schema version
     * @throws DatabaseException on database access error
     */
    void saveSnapshot(String playerId, byte[] snapshotData, int generatorVersion) throws DatabaseException;

    /**
     * Loads the raw binary snapshot payload for an active player save slot.
     *
     * @param playerId associated player profile identifier
     * @return Optional containing binary payload if an active save exists, otherwise empty
     * @throws DatabaseException on database access error
     */
    Optional<byte[]> loadSnapshot(String playerId) throws DatabaseException;

    /**
     * Retrieves the complete SaveGameEntity metadata and payload for a player.
     *
     * @param playerId associated player profile identifier
     * @return Optional containing SaveGameEntity if found, otherwise empty
     * @throws DatabaseException on database access error
     */
    Optional<SaveGameEntity> findByPlayerId(String playerId) throws DatabaseException;

    /**
     * Checks if a player has an active save slot present in the database.
     *
     * @param playerId associated player profile identifier
     * @return true if an active save game exists
     * @throws DatabaseException on database access error
     */
    boolean hasActiveSave(String playerId) throws DatabaseException;

    /**
     * Deletes the active save slot for a player upon run completion or player death.
     *
     * @param playerId associated player profile identifier
     * @throws DatabaseException on database access error
     */
    void deleteSnapshot(String playerId) throws DatabaseException;
}
