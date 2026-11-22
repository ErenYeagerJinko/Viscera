package com.viscera.service;

import com.viscera.api.dto.ProfileDto;
import com.viscera.api.dto.SettingsDto;
import com.viscera.exception.DatabaseException;
import com.viscera.exception.ProfileNotFoundException;
import com.viscera.exception.ValidationException;

import java.util.List;

/**
 * Service contract for player profile management, preference configuration,
 * and lifecycle operations per GDD §8.6 and plan.md §2.4.2.
 */
public interface ProfileService {

    /**
     * Creates a new player profile with default audio, keybinding, and accessibility settings.
     * Validates that the username is non-blank and unique.
     *
     * @param username requested player display name
     * @return created ProfileDto containing generated playerId and defaults
     * @throws ValidationException if the username is invalid or already taken
     * @throws DatabaseException   if a persistence error occurs
     */
    ProfileDto createProfile(String username) throws ValidationException, DatabaseException;

    /**
     * Retrieves an existing player profile by unique player identifier.
     *
     * @param playerId unique player identifier
     * @return ProfileDto containing profile and preference details
     * @throws ProfileNotFoundException if no profile matches the playerId
     * @throws ValidationException      if the playerId is null or empty
     * @throws DatabaseException        if a persistence error occurs
     */
    ProfileDto getProfile(String playerId) throws ProfileNotFoundException, ValidationException, DatabaseException;

    /**
     * Updates gameplay and accessibility preferences for an existing player profile.
     *
     * @param playerId unique player identifier
     * @param settings updated preference values
     * @throws ProfileNotFoundException if no profile matches the playerId
     * @throws ValidationException      if arguments are invalid
     * @throws DatabaseException        if a persistence error occurs
     */
    void updateSettings(String playerId, SettingsDto settings) throws ProfileNotFoundException, ValidationException, DatabaseException;

    /**
     * Deletes a player profile and cascades deletion across all associated settings, runs, and saves.
     *
     * @param playerId unique player identifier
     * @throws ProfileNotFoundException if no profile matches the playerId
     * @throws ValidationException      if the playerId is null or empty
     * @throws DatabaseException        if a persistence error occurs
     */
    void deleteProfile(String playerId) throws ProfileNotFoundException, ValidationException, DatabaseException;

    /**
     * Retrieves all registered player profiles ordered by creation date descending.
     *
     * @return list of ProfileDto records
     * @throws DatabaseException if a persistence error occurs
     */
    List<ProfileDto> getAllProfiles() throws DatabaseException;
}
