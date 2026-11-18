package com.viscera.exception;

/**
 * Base exception for errors occurring during snapshot binary serialization or deserialization.
 */
public class SnapshotException extends VisceraException {

    public SnapshotException(String message) {
        super(message);
    }

    public SnapshotException(String message, Throwable cause) {
        super(message, cause);
    }
}



