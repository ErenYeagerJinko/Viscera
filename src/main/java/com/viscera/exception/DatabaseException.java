package com.viscera.exception;

/**
 * Base exception for database connectivity, transaction, and SQL errors (GDD §8.8).
 */
public class DatabaseException extends VisceraException {

    public DatabaseException(String message) {
        super(message);
    }

    public DatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}



