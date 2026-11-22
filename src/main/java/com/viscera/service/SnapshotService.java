package com.viscera.service;

import com.viscera.exception.DatabaseException;
import com.viscera.exception.ValidationException;

import java.util.Optional;

/**
 * Service contract for game snapshots, persistence slots, and preferences export/import
 * per GDD §8.6 and plan.md §2.4.4.
 */
public interface SnapshotService {

    /**
     * Persists binary snapshot data into the active save slot for the specified player.
     *
     * @param playerId     unique player identifier
     * @param snapshotData serialized binary snapshot bytes
     * @param version      generator version
     * @throws ValidationException if inputs are invalid
     * @throws DatabaseException   if persistence fails
     */
    void saveGame(String playerId, byte[] snapshotData, int version) throws ValidationException, DatabaseException;

    /**
     * Loads the raw binary snapshot for an active player save slot.
     *
     * @param playerId unique player identifier
     * @return Optional containing binary payload if found, otherwise empty
     * @throws ValidationException if playerId is invalid
     * @throws DatabaseException   if database access fails
     */
    Optional<byte[]> loadGame(String playerId) throws ValidationException, DatabaseException;

    /**
     * Checks if a player has an active save slot present in the database.
     *
     * @param playerId unique player identifier
     * @return true if an active save exists
     * @throws ValidationException if playerId is invalid
     * @throws DatabaseException   if database access fails
     */
    boolean hasActiveSave(String playerId) throws ValidationException, DatabaseException;

    /**
     * Deletes the active save slot for a player upon run completion or death.
     *
     * @param playerId unique player identifier
     * @throws ValidationException if playerId is invalid
     * @throws DatabaseException   if database access fails
     */
    void deleteSave(String playerId) throws ValidationException, DatabaseException;
}
