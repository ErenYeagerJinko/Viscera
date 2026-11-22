package com.viscera.engine.pattern.observer;

import com.viscera.engine.model.Position;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GameEventBusTest {

    private GameEventBus eventBus;

    @BeforeEach
    void setUp() {
        eventBus = new GameEventBus();
    }

    @Test
    @DisplayName("Should deliver published event to registered specific subscriber")
    void testSubscribeAndPublishSpecificEvent() {
        List<GameEvent> received = new ArrayList<>();
        GameEventListener listener = received::add;

        eventBus.subscribe(DamageTakenEvent.class, listener);
        assertEquals(1, eventBus.getListenerCount(DamageTakenEvent.class));

        DamageTakenEvent damageEvent = new DamageTakenEvent(
                "entity-1", "MedicHost", 4, 16, new Position(3, 4), "ENEMY_ATTACK"
        );
        eventBus.publish(damageEvent);

        assertEquals(1, received.size());
        assertSame(damageEvent, received.getFirst());
    }

    @Test
    @DisplayName("Should deliver events to polymorphic supertype subscribers")
    void testPolymorphicSubscription() {
        List<GameEvent> globalEvents = new ArrayList<>();
        List<GameEvent> damageEvents = new ArrayList<>();

        eventBus.subscribe(GameEvent.class, globalEvents::add);
        eventBus.subscribe(DamageTakenEvent.class, damageEvents::add);

        DamageTakenEvent damage = new DamageTakenEvent(
                "host-1", "GuardHost", 5, 10, new Position(1, 1), "VENT"
        );
        FloorCompletedEvent floorComplete = new FloorCompletedEvent(1, 12, 650);

        eventBus.publish(damage);
        eventBus.publish(floorComplete);

        // Global subscriber for GameEvent.class should receive both events
        assertEquals(2, globalEvents.size());
        assertSame(damage, globalEvents.get(0));
        assertSame(floorComplete, globalEvents.get(1));

        // Specific subscriber should receive only the damage event
        assertEquals(1, damageEvents.size());
        assertSame(damage, damageEvents.get(0));
    }

    @Test
    @DisplayName("Should successfully unsubscribe a listener and decrease count")
    void testUnsubscribeListener() {
        List<GameEvent> received = new ArrayList<>();
        GameEventListener listener = received::add;

        eventBus.subscribe(GameOverEvent.class, listener);
        assertEquals(1, eventBus.getListenerCount(GameOverEvent.class));

        boolean removed = eventBus.unsubscribe(GameOverEvent.class, listener);
        assertTrue(removed);
        assertEquals(0, eventBus.getListenerCount(GameOverEvent.class));

        eventBus.publish(new GameOverEvent(false, 2, "HOSTLESS_EXHAUSTION"));
        assertTrue(received.isEmpty());

        // Unsubscribing non-existent listener should return false
        assertFalse(eventBus.unsubscribe(GameOverEvent.class, listener));
    }

    @Test
    @DisplayName("Should safely handle null parameters without throwing exceptions")
    void testNullSafety() {
        assertDoesNotThrow(() -> {
            eventBus.subscribe(null, event -> {});
            eventBus.subscribe(GameEvent.class, null);
            eventBus.unsubscribe(null, event -> {});
            eventBus.unsubscribe(GameEvent.class, null);
            eventBus.publish(null);
            assertEquals(0, eventBus.getListenerCount(null));
        });
    }

    @Test
    @DisplayName("Should clear all registered listeners across all event types")
    void testClearAllSubscriptions() {
        List<GameEvent> received = new ArrayList<>();
        eventBus.subscribe(HostDiedEvent.class, received::add);
        eventBus.subscribe(LieCaughtEvent.class, received::add);
        assertEquals(1, eventBus.getListenerCount(HostDiedEvent.class));
        assertEquals(1, eventBus.getListenerCount(LieCaughtEvent.class));

        eventBus.clear();

        assertEquals(0, eventBus.getListenerCount(HostDiedEvent.class));
        assertEquals(0, eventBus.getListenerCount(LieCaughtEvent.class));

        eventBus.publish(new HostDiedEvent("host-1", "Medic", new Position(2, 2), "COMBAT", true));
        assertTrue(received.isEmpty());
    }
}
