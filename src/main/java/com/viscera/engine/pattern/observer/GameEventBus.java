package com.viscera.engine.pattern.observer;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Synchronous event bus implementing the GoF Observer pattern.
 * Manages event subscriptions and dispatches domain events to registered listeners
 * across the simulation lifecycle.
 */
public class GameEventBus implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final Map<Class<? extends GameEvent>, List<GameEventListener>> listeners;

    public GameEventBus() {
        this.listeners = new ConcurrentHashMap<>();
    }

    /**
     * Subscribes a listener to a specific GameEvent type or hierarchy.
     *
     * @param eventType event class to listen for
     * @param listener  observer callback
     */
    public <T extends GameEvent> void subscribe(Class<T> eventType, GameEventListener listener) {
        if (eventType == null || listener == null) {
            return;
        }
        listeners.computeIfAbsent(eventType, k -> new CopyOnWriteArrayList<>()).add(listener);
    }

    /**
     * Unsubscribes a listener from a specific GameEvent type.
     *
     * @param eventType event class
     * @param listener  observer callback to remove
     * @return true if removed
     */
    public <T extends GameEvent> boolean unsubscribe(Class<T> eventType, GameEventListener listener) {
        if (eventType == null || listener == null) {
            return false;
        }
        List<GameEventListener> registered = listeners.get(eventType);
        if (registered != null) {
            boolean removed = registered.remove(listener);
            if (registered.isEmpty()) {
                listeners.remove(eventType);
            }
            return removed;
        }
        return false;
    }

    /**
     * Synchronously publishes a GameEvent to all registered listeners.
     * Notifies listeners registered for the exact event type as well as supertypes (e.g. GameEvent.class).
     *
     * @param event domain event to publish
     */
    public void publish(GameEvent event) {
        if (event == null) {
            return;
        }
        Class<? extends GameEvent> eventClass = event.getClass();
        for (Map.Entry<Class<? extends GameEvent>, List<GameEventListener>> entry : listeners.entrySet()) {
            if (entry.getKey().isAssignableFrom(eventClass)) {
                for (GameEventListener listener : entry.getValue()) {
                    listener.onEvent(event);
                }
            }
        }
    }

    /**
     * Returns the number of registered listeners for an event type.
     *
     * @param eventType event class
     * @return listener count
     */
    public int getListenerCount(Class<? extends GameEvent> eventType) {
        if (eventType == null) {
            return 0;
        }
        List<GameEventListener> list = listeners.get(eventType);
        return list != null ? list.size() : 0;
    }

    /**
     * Clears all registered subscriptions from this bus.
     */
    public void clear() {
        listeners.clear();
    }

    public boolean isEmpty() {
        return listeners.isEmpty();
    }
}
