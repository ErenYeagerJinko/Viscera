package com.viscera.snapshot;

import java.io.ObjectInputFilter;

/**
 * Deserialization security filter (NFR-13) implementing {@link ObjectInputFilter}.
 * Allow-lists com.viscera.* plus required java.lang / java.util classes, rejecting anything else.
 */
public class SnapshotFilter implements ObjectInputFilter {

    @Override
    public Status checkInput(FilterInfo filterInfo) {
        Class<?> serialClass = filterInfo.serialClass();
        if (serialClass == null) {
            return Status.UNDECIDED;
        }
        String className = serialClass.getName();
        if (className.startsWith("com.viscera.")
                || className.startsWith("java.lang.")
                || className.startsWith("java.util.")
                || className.startsWith("[Ljava.lang.")
                || className.startsWith("[Lcom.viscera.")) {
            return Status.ALLOWED;
        }
        return Status.REJECTED;
    }
}


