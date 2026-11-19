package com.viscera.exception;

/**
 * Thrown when a player profile ID is not found in the database.
 */
public class ProfileNotFoundException extends ResourceNotFoundException {

    public ProfileNotFoundException(String message) {
        super(message);
    }

    public ProfileNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}



