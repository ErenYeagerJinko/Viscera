package com.viscera.engine.pattern.factory;

import com.viscera.engine.model.DeepWaterHazard;
import com.viscera.engine.model.Hazard;
import com.viscera.engine.model.PoisonGasVentHazard;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.SpikeHazard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HazardFactoryTest {

    private HazardFactory factory;

    @BeforeEach
    void setUp() {
        factory = new HazardFactory();
    }

    @Test
    @DisplayName("Should create all standard hazard types")
    void testCreateHazardStandardTypes() {
        Position pos = new Position(1, 2);

        Hazard spikes = factory.createHazard("SPIKES", pos);
        assertInstanceOf(SpikeHazard.class, spikes);
        assertEquals(pos, spikes.getPosition());

        Hazard spikeSingular = factory.createHazard("spike", pos);
        assertInstanceOf(SpikeHazard.class, spikeSingular);

        Hazard gasVent = factory.createHazard("POISON_VENT", pos);
        assertInstanceOf(PoisonGasVentHazard.class, gasVent);

        Hazard poison = factory.createHazard("poison", pos);
        assertInstanceOf(PoisonGasVentHazard.class, poison);

        Hazard water = factory.createHazard("DEEP_WATER", pos);
        assertInstanceOf(DeepWaterHazard.class, water);

        Hazard waterSimple = factory.createHazard("water", pos);
        assertInstanceOf(DeepWaterHazard.class, waterSimple);
    }

    @Test
    @DisplayName("Should create hazard with custom identifier")
    void testCreateHazardWithCustomId() {
        Position pos = new Position(3, 3);
        Hazard hazard = factory.createHazard("SPIKES", "trap_01", pos);

        assertInstanceOf(SpikeHazard.class, hazard);
        assertEquals("trap_01", hazard.getId());
        assertEquals(pos, hazard.getPosition());
    }

    @Test
    @DisplayName("Should validate hazard types correctly")
    void testIsValidHazardType() {
        assertTrue(HazardFactory.isValidHazardType("SPIKES"));
        assertTrue(HazardFactory.isValidHazardType("spike"));
        assertTrue(HazardFactory.isValidHazardType("POISON_VENT"));
        assertTrue(HazardFactory.isValidHazardType("poison"));
        assertTrue(HazardFactory.isValidHazardType("DEEP_WATER"));
        assertTrue(HazardFactory.isValidHazardType("water"));

        assertFalse(HazardFactory.isValidHazardType("LAVA"));
        assertFalse(HazardFactory.isValidHazardType(null));
        assertFalse(HazardFactory.isValidHazardType(""));
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException on invalid or null parameters")
    void testInvalidParameters() {
        Position pos = new Position(1, 1);

        assertThrows(NullPointerException.class, () -> factory.createHazard("SPIKES", null));
        assertThrows(IllegalArgumentException.class, () -> factory.createHazard(null, pos));
        assertThrows(IllegalArgumentException.class, () -> factory.createHazard("ACID", pos));
    }

    @Test
    @DisplayName("Should return available hazard types")
    void testGetAvailableTypes() {
        List<String> types = HazardFactory.getAvailableTypes();
        assertTrue(types.containsAll(List.of("SPIKES", "POISON_VENT", "DEEP_WATER")));
        assertEquals(3, types.size());
    }
}
