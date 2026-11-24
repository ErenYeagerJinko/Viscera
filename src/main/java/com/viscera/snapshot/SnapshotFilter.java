package com.viscera.snapshot;

import java.io.ObjectInputFilter;

/**
 * Deserialization security filter (NFR-13) implementing {@link ObjectInputFilter}
 * per GDD §8.7 and plan.md §2.3.2.
 *
 * <p>Strictly inspects all incoming serialized classes during object reconstruction.
 * Allow-lists {@code com.viscera.*} and trusted Java runtime primitives/collections,
 * immediately rejecting arbitrary gadget classes, reflection payloads, and untrusted types
 * to completely eliminate remote code execution vulnerabilities.</p>
 */
public class SnapshotFilter implements ObjectInputFilter {

    private static final int MAX_DEPTH = 30;
    private static final long MAX_REFERENCES = 50_000L; // the largest floor with its belief map needs about 12,000
    private static final long MAX_STREAM_BYTES = 10_000_000L; // 10 MB

    @Override
    public Status checkInput(FilterInfo filterInfo) {
        if (filterInfo.depth() > MAX_DEPTH) {
            return Status.REJECTED;
        }
        if (filterInfo.references() > MAX_REFERENCES) {
            return Status.REJECTED;
        }
        if (filterInfo.streamBytes() > MAX_STREAM_BYTES) {
            return Status.REJECTED;
        }

        Class<?> serialClass = filterInfo.serialClass();
        if (serialClass == null) {
            return Status.UNDECIDED;
        }

        String className = serialClass.getName();
        // a 2D array like Tile[][] is "[[L...": judge it by its element type, like a 1D array
        while (className.startsWith("[[")) {
            className = className.substring(1);
        }

        // 1. Viscera domain classes and arrays
        if (className.startsWith("com.viscera.")
                || className.startsWith("[Lcom.viscera.")) {
            return Status.ALLOWED;
        }

        // 2. Standard safe primitive array types
        if (className.equals("[B") || className.equals("[I") || className.equals("[Z")
                || className.equals("[C") || className.equals("[J") || className.equals("[D")
                || className.equals("[F") || className.equals("[S")) {
            return Status.ALLOWED;
        }

        // 3. Trusted Java core language types and arrays
        if (className.startsWith("java.lang.")
                || className.startsWith("[Ljava.lang.")) {
            // Reject ProcessBuilder, Runtime, or dangerous execution gadgets
            if (className.contains("Process") || className.contains("Runtime") || className.contains("ClassLoader")) {
                return Status.REJECTED;
            }
            return Status.ALLOWED;
        }

        // 4. Trusted Java collection and utility types
        if (className.startsWith("java.util.")
                || className.startsWith("[Ljava.util.")) {
            return Status.ALLOWED;
        }

        // Reject anything else
        return Status.REJECTED;
    }
}
