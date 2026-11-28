package com.viscera.engine.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HazardTest {

    private static class ConcreteTestHazard extends Hazard {
        ConcreteTestHazard(Position pos, int damage, boolean hidden) {
            super("test_hazard", "Test Trap", pos, 1, damage, hidden);
        }

        @Override
        public void onEntityStep(Entity entity) {
            if (entity != null) {
                this.triggered = true;
                entity.takeDamage(damageOnContact);
            }
        }
    }

    @Test
    @DisplayName("Should initialize base hazard properties correctly")
    void testHazardInitialization() {
        Position pos = new Position(4, 4);
        ConcreteTestHazard hazard = new ConcreteTestHazard(pos, 5, true);

        assertEquals("Test Trap", hazard.getName());
        assertEquals(pos, hazard.getPosition());
        assertEquals(5, hazard.getDamageOnContact());
        assertTrue(hazard.isHiddenUntilVerified());
        assertFalse(hazard.isTriggered());
    }

    @Test
    @DisplayName("Should update triggered and hidden state")
    void testStateTransitions() {
        ConcreteTestHazard hazard = new ConcreteTestHazard(new Position(0, 0), 3, true);

        hazard.setHiddenUntilVerified(false);
        assertFalse(hazard.isHiddenUntilVerified());

        hazard.setTriggered(true);
        assertTrue(hazard.isTriggered());

        hazard.setDamageOnContact(10);
        assertEquals(10, hazard.getDamageOnContact());
    }

    @Test
    @DisplayName("Should trigger onEntityStep and apply damage")
    void testOnEntityStep() {
        ConcreteTestHazard hazard = new ConcreteTestHazard(new Position(1, 1), 4, true);
        CrawlerEnemy dummy = new CrawlerEnemy(new Position(1, 1));

        hazard.onEntityStep(dummy);
        assertTrue(hazard.isTriggered());
        assertEquals(16, dummy.getCurrentHp()); // 20 - 4
    }
}
