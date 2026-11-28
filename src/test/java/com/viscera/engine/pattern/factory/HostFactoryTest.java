package com.viscera.engine.pattern.factory;

import com.viscera.engine.model.BatHost;
import com.viscera.engine.model.GuardHost;
import com.viscera.engine.model.Host;
import com.viscera.engine.model.MedicHost;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.ScoutHost;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HostFactoryTest {

    private HostFactory factory;

    @BeforeEach
    void setUp() {
        factory = new HostFactory();
    }

    @Test
    @DisplayName("Should create all standard host types with default identifiers")
    void testCreateHostStandardTypes() {
        Position pos = new Position(3, 4);

        Host guard = factory.createHost("GUARD", pos);
        assertInstanceOf(GuardHost.class, guard);
        assertEquals(pos, guard.getPosition());

        Host bat = factory.createHost("bat", pos);
        assertInstanceOf(BatHost.class, bat);
        assertEquals(pos, bat.getPosition());

        Host scout = factory.createHost("ScoutHost", pos);
        assertInstanceOf(ScoutHost.class, scout);
        assertEquals(pos, scout.getPosition());

        Host medic = factory.createHost("MEDIC", pos);
        assertInstanceOf(MedicHost.class, medic);
        assertEquals(pos, medic.getPosition());
    }

    @Test
    @DisplayName("Should create host with explicit id and home section index")
    void testCreateHostWithCustomIdAndSection() {
        Position pos = new Position(5, 5);
        Host host = factory.createHost("GUARD", "custom_guard_01", pos, 2);

        assertInstanceOf(GuardHost.class, host);
        assertEquals("custom_guard_01", host.getId());
        assertEquals(pos, host.getPosition());
        assertEquals(2, host.getHomeSectionIndex());
    }

    @Test
    @DisplayName("Should validate host types correctly")
    void testIsValidHostType() {
        assertTrue(HostFactory.isValidHostType("GUARD"));
        assertTrue(HostFactory.isValidHostType("guardhost"));
        assertTrue(HostFactory.isValidHostType("bat"));
        assertTrue(HostFactory.isValidHostType("SCOUT"));
        assertTrue(HostFactory.isValidHostType("medic"));

        assertFalse(HostFactory.isValidHostType("UNKNOWN"));
        assertFalse(HostFactory.isValidHostType(null));
        assertFalse(HostFactory.isValidHostType(""));
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException on invalid or null parameters")
    void testInvalidParameters() {
        Position pos = new Position(1, 1);

        assertThrows(NullPointerException.class, () -> factory.createHost("GUARD", null));
        assertThrows(IllegalArgumentException.class, () -> factory.createHost(null, pos));
        assertThrows(IllegalArgumentException.class, () -> factory.createHost("DRAGON", pos));
    }

    @Test
    @DisplayName("Should return immutable available types list")
    void testGetAvailableTypes() {
        List<String> types = HostFactory.getAvailableTypes();
        assertTrue(types.containsAll(List.of("GUARD", "BAT", "SCOUT", "MEDIC", "DIVER", "GHOST", "MINER")));
        assertEquals(7, types.size());
    }
}
