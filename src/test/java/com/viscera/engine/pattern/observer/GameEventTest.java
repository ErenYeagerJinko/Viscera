package com.viscera.engine.pattern.observer;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GameEventTest {

    // Concrete test subclass to verify abstract GameEvent contracts
    private static class ConcreteTestEvent extends GameEvent {
        private static final long serialVersionUID = 1L;

        ConcreteTestEvent(String eventType, String description) {
            super(eventType, description);
        }

        ConcreteTestEvent(String eventType, String description, long timestamp) {
            super(eventType, description, timestamp);
        }
    }

    private static class AlternateTestEvent extends GameEvent {
        private static final long serialVersionUID = 1L;

        AlternateTestEvent(String eventType, String description) {
            super(eventType, description);
        }
    }

    @Test
    @DisplayName("Should initialize GameEvent with valid properties and non-zero timestamp")
    void testGameEventInitialization() {
        ConcreteTestEvent event = new ConcreteTestEvent("TEST_EVENT", "A test event occurred");

        assertEquals("TEST_EVENT", event.getEventType());
        assertEquals("A test event occurred", event.getDescription());
        assertTrue(event.getTimestamp() > 0);
    }

    @Test
    @DisplayName("Should initialize GameEvent with explicit timestamp")
    void testGameEventExplicitTimestamp() {
        long fixedTimestamp = 1700000000000L;
        ConcreteTestEvent event = new ConcreteTestEvent("CUSTOM_TIME", "Explicit timestamp", fixedTimestamp);

        assertEquals("CUSTOM_TIME", event.getEventType());
        assertEquals("Explicit timestamp", event.getDescription());
        assertEquals(fixedTimestamp, event.getTimestamp());
    }

    @Test
    @DisplayName("Should throw NullPointerException when eventType is null")
    void testNullEventTypeThrowsException() {
        assertThrows(NullPointerException.class, () -> new ConcreteTestEvent(null, "Description"));
    }

    @Test
    @DisplayName("Should default null description to empty string")
    void testNullDescriptionDefaultsToEmptyString() {
        ConcreteTestEvent event = new ConcreteTestEvent("TEST_TYPE", null);

        assertEquals("TEST_TYPE", event.getEventType());
        assertEquals("", event.getDescription());
    }

    @Test
    @DisplayName("Should verify equals and hashCode equality without timestamp dependency")
    void testEqualsAndHashCodeExcludesTimestamp() throws InterruptedException {
        // e1 and e2 have distinct timestamps but identical eventType and description
        ConcreteTestEvent e1 = new ConcreteTestEvent("COMBAT", "Damage taken", 1000L);
        ConcreteTestEvent e2 = new ConcreteTestEvent("COMBAT", "Damage taken", 2000L);
        ConcreteTestEvent eDifferentType = new ConcreteTestEvent("LOOT", "Damage taken", 1000L);
        ConcreteTestEvent eDifferentDesc = new ConcreteTestEvent("COMBAT", "Heal received", 1000L);
        AlternateTestEvent eDifferentClass = new AlternateTestEvent("COMBAT", "Damage taken");

        // Reflexive
        assertEquals(e1, e1);

        // Symmetric and timestamp-independent
        assertEquals(e1, e2);
        assertEquals(e2, e1);
        assertEquals(e1.hashCode(), e2.hashCode());

        // Inequality checks
        assertNotEquals(e1, eDifferentType);
        assertNotEquals(e1, eDifferentDesc);
        assertNotEquals(e1, eDifferentClass);
        assertNotEquals(null, e1);
        assertNotEquals("some string", e1);
    }

    @Test
    @DisplayName("Should contain class name, event type, description, and timestamp in toString")
    void testToStringContract() {
        ConcreteTestEvent event = new ConcreteTestEvent("STATUS_ALERT", "Low oxygen", 5555L);
        String str = event.toString();

        assertTrue(str.contains("ConcreteTestEvent"));
        assertTrue(str.contains("STATUS_ALERT"));
        assertTrue(str.contains("Low oxygen"));
        assertTrue(str.contains("5555"));
    }
}
