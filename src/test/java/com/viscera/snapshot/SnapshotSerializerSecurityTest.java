package com.viscera.snapshot;

import com.viscera.engine.belief.BeliefMap;
import com.viscera.engine.generation.SeededRandom;
import com.viscera.engine.model.CrawlerEnemy;
import com.viscera.engine.model.Parasite;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.Relic;
import com.viscera.engine.model.RelicType;
import com.viscera.engine.model.ScoutHost;
import com.viscera.exception.SnapshotCorruptedException;
import com.viscera.exception.SnapshotException;
import com.viscera.exception.VersionMismatchException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.ObjectInputFilter;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("SnapshotSerializer & Security Filter Tests (ANS-08)")
class SnapshotSerializerSecurityTest {

    private SnapshotSerializer serializer;
    private SnapshotFilter filter;

    @BeforeEach
    void setUp() {
        filter = new SnapshotFilter();
        serializer = new SnapshotSerializer(filter);
    }

    @Test
    @DisplayName("Successfully serialize and deserialize complete RunSnapshot")
    void testSerializeAndDeserializeRunSnapshotSuccess() throws SnapshotException {
        Parasite parasite = new Parasite("p_001", new Position(2, 3));
        ScoutHost host = new ScoutHost("host_scout", new Position(2, 3));
        BeliefMap beliefMap = new BeliefMap();
        CrawlerEnemy enemy = new CrawlerEnemy("crawler_1", new Position(5, 5));
        Relic relic = new Relic(RelicType.IRON_PLATING);
        SeededRandom random = new SeededRandom(987654321L);

        RunSnapshot original = new RunSnapshot(
                1, 987654321L, 2, 1, 45, 80,
                parasite, host, beliefMap, List.of(enemy), List.of(relic), random
        );

        byte[] serializedBytes = serializer.serialize(original);
        assertNotNull(serializedBytes);
        assertTrue(serializedBytes.length > 0);

        RunSnapshot restored = serializer.deserialize(serializedBytes, RunSnapshot.class);
        assertNotNull(restored);
        assertEquals(1, restored.getGeneratorVersion());
        assertEquals(987654321L, restored.getSeed());
        assertEquals(2, restored.getFloorIndex());
        assertEquals(1, restored.getSectionIndex());
        assertEquals(45, restored.getTurnCount());
        assertEquals(80, restored.getTrustScore());
        assertEquals("p_001", restored.getParasiteState().getId());
        assertEquals("host_scout", restored.getActiveHostState().getId());
        assertEquals(1, restored.getEnemyStates().size());
        assertEquals("crawler_1", restored.getEnemyStates().get(0).getId());
        assertEquals(1, restored.getRelics().size());
        assertEquals(RelicType.IRON_PLATING, restored.getRelics().get(0).getType());
    }

    @Test
    @DisplayName("Successfully serialize and deserialize SettingsSnapshot")
    void testSerializeAndDeserializeSettingsSnapshotSuccess() throws SnapshotException {
        Map<String, String> keyBindings = Map.of("UP", "W", "DOWN", "S", "LEFT", "A", "RIGHT", "D");
        SettingsSnapshot original = new SettingsSnapshot(75, keyBindings, true, false);

        byte[] serializedBytes = serializer.serialize(original);
        assertNotNull(serializedBytes);

        SettingsSnapshot restored = serializer.deserialize(serializedBytes, SettingsSnapshot.class);
        assertNotNull(restored);
        assertEquals(75, restored.getVolume());
        assertTrue(restored.isColorblindPalette());
        assertFalse(restored.isReducedMotion());
        assertEquals("W", restored.getKeyBindings().get("UP"));
    }

    @Test
    @DisplayName("Reject deserialization when payload checksum is tampered with")
    void testDeserializationRejectsTamperedPayload() throws SnapshotException {
        SettingsSnapshot settings = new SettingsSnapshot(90, Map.of("ACTION", "SPACE"), false, false);
        byte[] serializedBytes = serializer.serialize(settings);

        // Tamper with the payload (modify the last byte)
        serializedBytes[serializedBytes.length - 1] ^= 0xFF;

        assertThrows(SnapshotCorruptedException.class, () ->
                serializer.deserialize(serializedBytes, SettingsSnapshot.class));
    }

    @Test
    @DisplayName("Reject deserialization of null or empty payload")
    void testDeserializationRejectsNullOrEmptyData() {
        assertThrows(SnapshotCorruptedException.class, () ->
                serializer.deserialize(null, SettingsSnapshot.class));
        assertThrows(SnapshotCorruptedException.class, () ->
                serializer.deserialize(new byte[0], SettingsSnapshot.class));
    }

    @Test
    @DisplayName("Reject deserialization of corrupted or truncated bytes")
    void testDeserializationRejectsCorruptedStream() {
        byte[] corrupted = new byte[]{'V', 'I', 'S', 'C', 0, 1, 2, 3, 4, 5, 6, 7, 8, 9};
        assertThrows(SnapshotCorruptedException.class, () ->
                serializer.deserialize(corrupted, RunSnapshot.class));
    }

    @Test
    @DisplayName("Reject RunSnapshot when generator version does not match current version")
    void testDeserializationVersionMismatch() throws SnapshotException {
        RunSnapshot snapshot = new RunSnapshot();
        snapshot.setGeneratorVersion(99); // Unsupported generator schema version

        byte[] serializedBytes = serializer.serialize(snapshot);

        assertThrows(VersionMismatchException.class, () ->
                serializer.deserialize(serializedBytes, RunSnapshot.class));
    }

    @Test
    @DisplayName("Reject deserialization when payload does not match expected target class")
    void testDeserializationTypeMismatch() throws SnapshotException {
        SettingsSnapshot settings = new SettingsSnapshot(50, Map.of(), false, false);
        byte[] serializedBytes = serializer.serialize(settings);

        assertThrows(SnapshotCorruptedException.class, () ->
                serializer.deserialize(serializedBytes, RunSnapshot.class));
    }

    @Test
    @DisplayName("SnapshotFilter allow-lists com.viscera and Java core collections/primitives")
    void testSnapshotFilterAllowList() {
        ObjectInputFilter.FilterInfo allowedViscera = new DummyFilterInfo(RunSnapshot.class);
        assertEquals(ObjectInputFilter.Status.ALLOWED, filter.checkInput(allowedViscera));

        ObjectInputFilter.FilterInfo allowedJavaUtil = new DummyFilterInfo(java.util.ArrayList.class);
        assertEquals(ObjectInputFilter.Status.ALLOWED, filter.checkInput(allowedJavaUtil));

        ObjectInputFilter.FilterInfo allowedByteArray = new DummyFilterInfo(byte[].class);
        assertEquals(ObjectInputFilter.Status.ALLOWED, filter.checkInput(allowedByteArray));

        ObjectInputFilter.FilterInfo allowedString = new DummyFilterInfo(String.class);
        assertEquals(ObjectInputFilter.Status.ALLOWED, filter.checkInput(allowedString));
    }

    @Test
    @DisplayName("SnapshotFilter rejects untrusted external classes (NFR-13 vulnerability defense)")
    void testSnapshotFilterRejectsUntrustedClasses() throws Exception {
        // Class outside allowed packages (e.g. java.io.File, java.net.URI, java.lang.ProcessBuilder)
        ObjectInputFilter.FilterInfo untrustedIo = new DummyFilterInfo(java.io.File.class);
        assertEquals(ObjectInputFilter.Status.REJECTED, filter.checkInput(untrustedIo));

        ObjectInputFilter.FilterInfo untrustedProcess = new DummyFilterInfo(ProcessBuilder.class);
        assertEquals(ObjectInputFilter.Status.REJECTED, filter.checkInput(untrustedProcess));

        // Attempting to deserialize a serialized untrusted class (java.io.File) directly throws SnapshotCorruptedException
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
            oos.writeObject(new java.io.File("/etc/shadow"));
        }
        byte[] rawUntrustedBytes = baos.toByteArray();

        assertThrows(SnapshotCorruptedException.class, () ->
                serializer.deserialize(rawUntrustedBytes, Object.class));
    }

    // --- Helper classes for testing security filter ---

    private static class DummyFilterInfo implements ObjectInputFilter.FilterInfo {
        private final Class<?> serialClass;

        public DummyFilterInfo(Class<?> serialClass) {
            this.serialClass = serialClass;
        }

        @Override
        public Class<?> serialClass() {
            return serialClass;
        }

        @Override
        public long arrayLength() {
            return 0;
        }

        @Override
        public long depth() {
            return 1;
        }

        @Override
        public long references() {
            return 1;
        }

        @Override
        public long streamBytes() {
            return 100;
        }
    }
}
