package com.viscera.engine.pattern.observer;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Base abstract class for all discrete domain events in the Viscera game engine.
 * Dispatched synchronously via the GameEventBus to notify observers (UI, audio,
 * animation triggers, and persistence services).
 */
public abstract class GameEvent implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final String eventType;
    private final String description;
    private final long timestamp;

    protected GameEvent(String eventType, String description) {
        this(eventType, description, System.currentTimeMillis());
    }

    protected GameEvent(String eventType, String description, long timestamp) {
        this.eventType = Objects.requireNonNull(eventType, "eventType must not be null");
        this.description = (description != null) ? description : "";
        this.timestamp = timestamp;
    }

    public String getEventType() {
        return eventType;
    }

    public String getDescription() {
        return description;
    }

    public long getTimestamp() {
        return timestamp;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        GameEvent gameEvent = (GameEvent) o;
        return timestamp == gameEvent.timestamp &&
                Objects.equals(eventType, gameEvent.eventType) &&
                Objects.equals(description, gameEvent.description);
    }

    @Override
    public int hashCode() {
        return Objects.hash(eventType, description, timestamp);
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "{" +
                "type='" + eventType + '\'' +
                ", desc='" + description + '\'' +
                ", time=" + timestamp +
                '}';
    }
}
