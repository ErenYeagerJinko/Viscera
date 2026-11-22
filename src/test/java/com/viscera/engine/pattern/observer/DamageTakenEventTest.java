package com.viscera.engine.pattern.observer;

import com.viscera.engine.model.CrawlerEnemy;
import com.viscera.engine.model.Position;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DamageTakenEventTest {

    @Test
    @DisplayName("Should initialize event fields and verify fatality flag")
    void testDamageTakenEventFields() {
        Position pos = new Position(3, 4);
        DamageTakenEvent event = new DamageTakenEvent(
                "host_1", "Guard", 6, 24, pos, "HAZARD"
        );

        assertEquals("DAMAGE_TAKEN", event.getEventType());
        assertEquals("host_1", event.getTargetEntityId());
        assertEquals("Guard", event.getTargetEntityName());
        assertEquals(6, event.getDamageAmount());
        assertEquals(24, event.getRemainingHp());
        assertEquals(pos, event.getPosition());
        assertEquals("HAZARD", event.getDamageSource());
        assertFalse(event.isFatal());
        assertTrue(event.getDescription().contains("Guard sustained 6 damage"));
        assertTrue(event.getTimestamp() > 0);
    }

    @Test
    @DisplayName("Should initialize cleanly from an Entity instance")
    void testEntityConstructor() {
        CrawlerEnemy crawler = new CrawlerEnemy(new Position(1, 2));
        crawler.takeDamage(12);

        DamageTakenEvent event = new DamageTakenEvent(crawler, 12, crawler.getPosition(), "COMBAT");

        assertEquals(crawler.getId(), event.getTargetEntityId());
        assertEquals(crawler.getName(), event.getTargetEntityName());
        assertEquals(12, event.getDamageAmount());
        assertEquals(crawler.getCurrentHp(), event.getRemainingHp());
        assertTrue(event.isFatal()); // Crawler has 12 HP, so 0 HP remaining
    }

    @Test
    @DisplayName("Should verify equals, hashCode, and toString contracts")
    void testEqualsAndHashCode() {
        Position pos = new Position(2, 2);
        DamageTakenEvent e1 = new DamageTakenEvent("e1", "Host", 5, 10, pos, "VENT");
        DamageTakenEvent e2 = new DamageTakenEvent("e1", "Host", 5, 10, pos, "VENT");
        DamageTakenEvent e3 = new DamageTakenEvent("e2", "Enemy", 3, 2, pos, "MELEE");

        assertEquals(e1, e2);
        assertNotEquals(e1, e3);
        assertEquals(e1.hashCode(), e2.hashCode());
        assertTrue(e1.toString().contains("DamageTakenEvent"));
    }
}
