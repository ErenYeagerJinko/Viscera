package com.viscera.engine.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RelicTypeTest {

    @Test
    @DisplayName("Should contain all 6 canonical GDD relic types")
    void testCanonicalRelicTypes() {
        RelicType[] types = RelicType.values();
        assertEquals(6, types.length);

        assertNotNull(RelicType.valueOf("IRON_PLATING"));
        assertNotNull(RelicType.valueOf("SENSORY_WEB"));
        assertNotNull(RelicType.valueOf("LIE_DETECTOR_OPTIC"));
        assertNotNull(RelicType.valueOf("PHANTOM_STRIDE"));
        assertNotNull(RelicType.valueOf("VIRAL_SYMBIOSIS"));
        assertNotNull(RelicType.valueOf("CHRONO_ANCHOR"));
    }

    @Test
    @DisplayName("Should verify each relic has non-null display name and description")
    void testRelicMetadata() {
        for (RelicType type : RelicType.values()) {
            assertNotNull(type.getDisplayName());
            assertFalse(type.getDisplayName().isBlank());
            assertNotNull(type.getDescription());
            assertFalse(type.getDescription().isBlank());
            assertTrue(type.getDefaultModifierValue() > 0);
        }
    }
}
