package com.viscera.service;

import com.viscera.exception.DatabaseException;
import com.viscera.exception.ValidationException;

import java.util.Optional;

/**
 * Service contract for persisting, loading, checking, and deleting binary save-game snapshots
 * per GDD §8.6 and plan.md §2.1.3, §2.4.4.
 */
public interface SaveGameService {

    /**
     * Saves or replaces a player's binary game state snapshot.
     *
     * @param playerId     unique player identifier
     * @param snapshotData serialized binary snapshot payload
     * @param version      generator/schema version
     * @throws ValidationException if arguments are null or invalid
     * @throws DatabaseException   if a database error occurs
     */
    void saveGame(String playerId, byte[] snapshotData, int version) throws ValidationException, DatabaseException;

    /**
     * Loads the raw binary snapshot payload for an active player save slot.
     *
     * @param playerId unique player identifier
     * @return Optional containing binary payload if an active save exists, otherwise empty
     * @throws ValidationException if playerId is null or blank
     * @throws DatabaseException   if a database error occurs
     */
    Optional<byte[]> loadGame(String playerId) throws ValidationException, DatabaseException;

    /**
     * Checks if a player has an active save slot present in the database.
     *
     * @param playerId unique player identifier
     * @return true if an active save game exists
     * @throws ValidationException if playerId is null or blank
     * @throws DatabaseException   if a database error occurs
     */
    boolean hasActiveSave(String playerId) throws ValidationException, DatabaseException;

    /**
     * Deletes the active save slot for a player upon run completion or player death.
     *
     * @param playerId unique player identifier
     * @throws ValidationException if playerId is null or blank
     * @throws DatabaseException   if a database error occurs
     */
    void deleteSave(String playerId) throws ValidationException, DatabaseException;
}
