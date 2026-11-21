package com.viscera.engine.pattern.observer;

import java.io.Serializable;

/**
 * Observer pattern subscriber interface for receiving synchronous domain events
 * dispatched from the GameEventBus during turn simulation.
 */
@FunctionalInterface
public interface GameEventListener extends Serializable {

    /**
     * Invoked synchronously when a published GameEvent matches this subscriber.
     *
     * @param event published domain event
     */
    void onEvent(GameEvent event);
}
