package com.viscera.dal.dao;

import com.viscera.dal.dto.PlayerDto;
import com.viscera.exception.DatabaseException;

import java.util.List;
import java.util.Optional;

/**
 * Data Access Object interface for player profile and configuration management per GDD §8.6 and plan.md §2.1.3.
 */
public interface ProfileDao {

    /**
     * Finds a player profile and settings by player ID.
     *
     * @param playerId unique player identifier
     * @return Optional containing PlayerDto if found, otherwise empty
     * @throws DatabaseException on database access error
     */
    Optional<PlayerDto> findById(String playerId) throws DatabaseException;

    /**
     * Finds a player profile and settings by unique username.
     *
     * @param username player display name
     * @return Optional containing PlayerDto if found, otherwise empty
     * @throws DatabaseException on database access error
     */
    Optional<PlayerDto> findByUsername(String username) throws DatabaseException;

    /**
     * Retrieves all registered player profiles ordered by creation date descending.
     *
     * @return list of PlayerDto records
     * @throws DatabaseException on database access error
     */
    List<PlayerDto> findAll() throws DatabaseException;

    /**
     * Inserts a new player profile and associated settings atomically.
     *
     * @param player profile data to persist
     * @throws DatabaseException on database access error or constraint violation
     */
    void insert(PlayerDto player) throws DatabaseException;

    /**
     * Updates player settings and profile details.
     *
     * @param player updated profile data
     * @throws DatabaseException on database access error
     */
    void update(PlayerDto player) throws DatabaseException;

    /**
     * Deletes a player profile and cascades to all child settings, runs, and saves.
     *
     * @param playerId unique player identifier
     * @throws DatabaseException on database access error
     */
    void delete(String playerId) throws DatabaseException;
}
