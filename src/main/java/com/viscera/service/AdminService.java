package com.viscera.service;

import com.viscera.api.dto.ContentUpdateDto;
import com.viscera.exception.AuthenticationException;
import com.viscera.exception.DatabaseException;
import com.viscera.exception.ResourceNotFoundException;
import com.viscera.exception.ValidationException;
import com.viscera.orm.entity.ContentDefinitionEntity;

import java.util.List;

/**
 * Unified administrative service interface for credential verification, content/balance
 * maintenance, and leaderboard sanitization per GDD §8.7 and plan.md §2.4.5.
 */
public interface AdminService {

    /**
     * Authenticates an administrator against stored credentials.
     *
     * @param username admin account username
     * @param password raw password
     * @return true if authentication succeeds
     * @throws AuthenticationException if credentials are invalid
     * @throws ValidationException     if inputs are empty
     * @throws DatabaseException       if a database error occurs
     */
    boolean authenticate(String username, String password)
            throws AuthenticationException, ValidationException, DatabaseException;

    /**
     * Registers a new administrator account.
     *
     * @param username unique username
     * @param password raw password
     * @throws ValidationException if inputs are invalid or username is duplicate
     * @throws DatabaseException   if a database error occurs
     */
    void registerAdmin(String username, String password)
            throws ValidationException, DatabaseException;

    /**
     * Retrieves all seeded and customized content balance definitions.
     *
     * @return list of all ContentDefinitionEntity records
     * @throws DatabaseException if a database error occurs
     */
    List<ContentDefinitionEntity> getAllContent() throws DatabaseException;

    /**
     * Validates and updates base values (HP, cooldown, accuracy, cost) for a content definition.
     *
     * @param update content balance modifications
     * @throws ValidationException       if parameters are invalid
     * @throws ResourceNotFoundException if content record does not exist
     * @throws DatabaseException        if a database error occurs
     */
    void updateGameContent(ContentUpdateDto update)
            throws ValidationException, ResourceNotFoundException, DatabaseException;

    /**
     * Removes or purges fraudulent, tampered, or corrupted leaderboard records.
     *
     * @param runId unique identifier of the run to purge
     * @throws ValidationException if runId is null or blank
     * @throws DatabaseException   if a database error occurs
     */
    void purgeInvalidScore(String runId)
            throws ValidationException, DatabaseException;
}
