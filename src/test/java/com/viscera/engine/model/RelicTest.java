package com.viscera.engine.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RelicTest {

    @Test
    @DisplayName("Should initialize relic from RelicType defaults")
    void testConvenienceConstructor() {
        Relic relic = new Relic(RelicType.IRON_PLATING);

        assertNotNull(relic.getId());
        assertEquals(RelicType.IRON_PLATING.getDisplayName(), relic.getName());
        assertEquals(RelicType.IRON_PLATING, relic.getType());
        assertEquals(RelicType.IRON_PLATING.getDescription(), relic.getDescription());
        assertEquals(1, relic.getModifierValue());
    }

    @Test
    @DisplayName("Should initialize custom relic attributes")
    void testExplicitConstructor() {
        Relic custom = new Relic("optic_01", "Precision Optic", RelicType.LIE_DETECTOR_OPTIC, "Custom description", 25);

        assertEquals("optic_01", custom.getId());
        assertEquals("Precision Optic", custom.getName());
        assertEquals(RelicType.LIE_DETECTOR_OPTIC, custom.getType());
        assertEquals("Custom description", custom.getDescription());
        assertEquals(25, custom.getModifierValue());
    }

    @Test
    @DisplayName("Should verify value equality based on relic ID")
    void testEquality() {
        Relic r1 = new Relic("relic_a", "Plate 1", RelicType.IRON_PLATING, "Desc", 1);
        Relic r2 = new Relic("relic_a", "Plate 2", RelicType.IRON_PLATING, "Other", 2);
        Relic r3 = new Relic("relic_b", "Plate 1", RelicType.IRON_PLATING, "Desc", 1);

        assertEquals(r1, r2);
        assertNotEquals(r1, r3);
        assertEquals(r1.hashCode(), r2.hashCode());
    }
}
