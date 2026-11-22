package com.viscera.service;

import com.viscera.exception.AuthenticationException;
import com.viscera.exception.DatabaseException;
import com.viscera.exception.ValidationException;

/**
 * Service contract for administrator authentication and account registration
 * using salted cryptographic password hashing per GDD §8.7 and plan.md §2.4.5.
 */
public interface AdminAuthService {

    /**
     * Authenticates an administrator against stored salted cryptographic credentials.
     * On success, updates the administrator's last login audit timestamp.
     *
     * @param username admin account username
     * @param password raw plain-text password
     * @return true if credentials match
     * @throws AuthenticationException if credentials do not match or user is not found
     * @throws ValidationException     if username or password is blank
     * @throws DatabaseException       if a database error occurs
     */
    boolean authenticate(String username, String password)
            throws AuthenticationException, ValidationException, DatabaseException;

    /**
     * Registers a new administrator account with a cryptographically generated salt
     * and SHA-256 password hash.
     *
     * @param username new administrator username
     * @param password new administrator password
     * @throws ValidationException if arguments are invalid or username already exists
     * @throws DatabaseException   if a database error occurs
     */
    void registerAdmin(String username, String password)
            throws ValidationException, DatabaseException;
}
