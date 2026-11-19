package com.viscera.exception;

/**
 * Thrown when a game save or settings snapshot fails deserialization, contains
 * tampered bytes, or violates the whitelist (GDD §8.7).
 */
public class SnapshotCorruptedException extends SnapshotException {

    public SnapshotCorruptedException(String message) {
        super(message);
    }

    public SnapshotCorruptedException(String message, Throwable cause) {
        super(message, cause);
    }
}



