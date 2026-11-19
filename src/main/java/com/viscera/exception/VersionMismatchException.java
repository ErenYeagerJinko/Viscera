package com.viscera.exception;

/**
 * Thrown when attempting to resume a save or process a run created with an incompatible
 * procedural generator version (GDD §5.3).
 */
public class VersionMismatchException extends SnapshotException {

    public VersionMismatchException(String message) {
        super(message);
    }

    public VersionMismatchException(String message, Throwable cause) {
        super(message, cause);
    }
}



