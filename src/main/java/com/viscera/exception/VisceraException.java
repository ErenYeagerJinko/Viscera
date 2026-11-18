package com.viscera.exception;

/**
 * Root checked base exception for all domain, persistence, API, and serialization
 * errors within the Viscera: Hollow Hosts system.
 */
public class VisceraException extends Exception {

    public VisceraException(String message) {
        super(message);
    }

    public VisceraException(String message, Throwable cause) {
        super(message, cause);
    }

    public VisceraException(Throwable cause) {
        super(cause);
    }
}



