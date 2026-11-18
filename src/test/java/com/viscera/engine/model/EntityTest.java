package com.viscera.engine.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EntityTest {

    static class TestEntity extends Entity {
        public TestEntity(String id, String name, Position pos, int maxHp) {
            super(id, name, pos, maxHp);
        }
    }

    @Test
    @DisplayName("Entity tracks position, HP, and alive status")
    void testEntityLifecycle() {
        TestEntity entity = new TestEntity("ent_1", "Dummy", new Position(2, 3), 20);

        assertEquals("ent_1", entity.getId());
        assertEquals("Dummy", entity.getName());
        assertEquals(new Position(2, 3), entity.getPosition());
        assertEquals(20, entity.getCurrentHp());
        assertEquals(20, entity.getMaxHp());
        assertTrue(entity.isAlive());

        entity.takeDamage(5);
        assertEquals(15, entity.getCurrentHp());
        assertTrue(entity.isAlive());

        entity.heal(3);
        assertEquals(18, entity.getCurrentHp());

        entity.heal(10);
        assertEquals(20, entity.getCurrentHp());

        entity.takeDamage(25);
        assertEquals(0, entity.getCurrentHp());
        assertFalse(entity.isAlive());
    }

    @Test
    @DisplayName("Entity equality is based on unique ID")
    void testEntityEquality() {
        TestEntity e1 = new TestEntity("ent_1", "Dummy A", new Position(0, 0), 10);
        TestEntity e2 = new TestEntity("ent_1", "Dummy B", new Position(5, 5), 20);
        TestEntity e3 = new TestEntity("ent_2", "Dummy A", new Position(0, 0), 10);

        assertEquals(e1, e2);
        assertEquals(e1.hashCode(), e2.hashCode());
        assertNotEquals(e1, e3);
    }
}
