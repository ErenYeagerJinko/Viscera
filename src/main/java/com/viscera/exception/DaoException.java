package com.viscera.exception;

/**
 * Thrown when a Data Access Object encounters a low-level SQL error,
 * database constraint violation, or connection failure.
 */
public class DaoException extends DatabaseException {

    public DaoException(String message) {
        super(message);
    }

    public DaoException(String message, Throwable cause) {
        super(message, cause);
    }
}



