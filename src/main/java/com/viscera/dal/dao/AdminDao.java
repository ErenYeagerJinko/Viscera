package com.viscera.dal.dao;

import com.viscera.exception.DatabaseException;
import com.viscera.orm.entity.AdminAccountEntity;

import java.util.Optional;

/**
 * Data Access Object interface for administrator authentication accounts per GDD §8.6 and plan.md §2.1.3.
 */
public interface AdminDao {

    /**
     * Retrieves an administrator account by its unique username.
     *
     * @param username admin username
     * @return Optional containing AdminAccountEntity if found, otherwise empty
     * @throws DatabaseException on database access error
     */
    Optional<AdminAccountEntity> findByUsername(String username) throws DatabaseException;

    /**
     * Retrieves an administrator account by its unique ID.
     *
     * @param adminId unique admin record identifier
     * @return Optional containing AdminAccountEntity if found, otherwise empty
     * @throws DatabaseException on database access error
     */
    Optional<AdminAccountEntity> findById(String adminId) throws DatabaseException;

    /**
     * Creates a new administrator authentication record.
     *
     * @param admin account credentials to persist
     * @throws DatabaseException on database access error or username collision
     */
    void insertAdmin(AdminAccountEntity admin) throws DatabaseException;

    /**
     * Updates the last successful login timestamp for an administrator.
     *
     * @param adminId administrator ID
     * @param lastLogin ISO-8601 timestamp string
     * @throws DatabaseException on database access error
     */
    void updateLastLogin(String adminId, String lastLogin) throws DatabaseException;
}
