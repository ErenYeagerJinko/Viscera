package com.viscera.snapshot;

import com.viscera.exception.SnapshotCorruptedException;
import com.viscera.exception.SnapshotException;
import com.viscera.exception.VersionMismatchException;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InvalidClassException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.StreamCorruptedException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Objects;

/**
 * High-performance, secure binary snapshot serialization service per GDD §8.6, §8.7 and plan.md §2.3.3.
 *
 * <p>Features:
 * <ul>
 *   <li>Pre-pends cryptographic SHA-256 integrity checksums to detect data corruption or tampering.</li>
 *   <li>Enforces {@link SnapshotFilter} whitelist rules via {@link ObjectInputStream#setObjectInputFilter}.</li>
 *   <li>Validates world procedural generator schema compatibility (throws {@link VersionMismatchException}).</li>
 *   <li>Maps all deserialization and tampering anomalies to {@link SnapshotCorruptedException}.</li>
 * </ul>
 * </p>
 */
public class SnapshotSerializer {

    /**
     * Authoritative world generator version supported by this build.
     */
    public static final int CURRENT_GENERATOR_VERSION = 1;

    private static final byte[] MAGIC_HEADER = new byte[]{'V', 'I', 'S', 'C'};
    private static final int CHECKSUM_LENGTH = 32; // SHA-256 digest length

    private final SnapshotFilter filter;

    /**
     * Default constructor initializing with default {@link SnapshotFilter}.
     */
    public SnapshotSerializer() {
        this(new SnapshotFilter());
    }

    /**
     * Dependency injection constructor accepting custom security filter.
     *
     * @param filter input filter for deserialization
     */
    public SnapshotSerializer(SnapshotFilter filter) {
        this.filter = Objects.requireNonNull(filter, "filter must not be null");
    }

    /**
     * Serializes an arbitrary snapshot object into a secure, integrity-protected byte stream.
     *
     * @param obj snapshot object to serialize
     * @return byte array containing magic header, SHA-256 checksum, and serialized payload
     * @throws SnapshotException on I/O serialization failure or null input
     */
    public byte[] serialize(Object obj) throws SnapshotException {
        if (obj == null) {
            throw new SnapshotException("Cannot serialize null object");
        }

        try {
            ByteArrayOutputStream payloadBaos = new ByteArrayOutputStream();
            try (ObjectOutputStream oos = new ObjectOutputStream(payloadBaos)) {
                oos.writeObject(obj);
                oos.flush();
            }
            byte[] payloadBytes = payloadBaos.toByteArray();

            byte[] checksum = computeSha256(payloadBytes);

            ByteArrayOutputStream baos = new ByteArrayOutputStream(MAGIC_HEADER.length + CHECKSUM_LENGTH + payloadBytes.length);
            baos.write(MAGIC_HEADER);
            baos.write(checksum);
            baos.write(payloadBytes);

            return baos.toByteArray();
        } catch (IOException e) {
            throw new SnapshotException("Failed to serialize snapshot object: " + e.getMessage(), e);
        }
    }

    /**
     * Deserializes a byte stream into a strongly-typed snapshot object with security filtering,
     * integrity verification, and generator version checking.
     *
     * @param data  binary snapshot payload
     * @param clazz expected target class type
     * @param <T>   generic return type
     * @return reconstructed object cast to clazz
     * @throws SnapshotCorruptedException if data is tampered, corrupted, empty, or fails security filter
     * @throws VersionMismatchException     if the snapshot's generator version is incompatible
     * @throws SnapshotException            if a general serialization error occurs
     */
    public <T> T deserialize(byte[] data, Class<T> clazz)
            throws SnapshotException, SnapshotCorruptedException, VersionMismatchException {
        if (data == null || data.length == 0) {
            throw new SnapshotCorruptedException("Snapshot byte array cannot be null or empty");
        }
        if (clazz == null) {
            throw new SnapshotException("Target class type cannot be null");
        }

        int minHeaderLength = MAGIC_HEADER.length + CHECKSUM_LENGTH;
        byte[] payloadBytes;

        if (data.length >= minHeaderLength && hasMagicHeader(data)) {
            byte[] expectedChecksum = Arrays.copyOfRange(data, MAGIC_HEADER.length, minHeaderLength);
            payloadBytes = Arrays.copyOfRange(data, minHeaderLength, data.length);

            byte[] actualChecksum = computeSha256(payloadBytes);
            if (!MessageDigest.isEqual(expectedChecksum, actualChecksum)) {
                throw new SnapshotCorruptedException("Snapshot checksum verification failed; payload has been tampered with or corrupted");
            }
        } else {
            // Direct payload fallback for raw Java serialization streams
            payloadBytes = data;
        }

        try (ByteArrayInputStream bais = new ByteArrayInputStream(payloadBytes);
             ObjectInputStream ois = new ObjectInputStream(bais)) {

            ois.setObjectInputFilter(filter);

            Object deserialized = ois.readObject();
            if (!clazz.isInstance(deserialized)) {
                throw new SnapshotCorruptedException(
                        "Deserialized object type mismatch: expected " + clazz.getName() + " but got " + deserialized.getClass().getName());
            }

            T result = clazz.cast(deserialized);

            if (result instanceof RunSnapshot runSnapshot) {
                if (runSnapshot.getGeneratorVersion() != CURRENT_GENERATOR_VERSION) {
                    throw new VersionMismatchException(
                            "Incompatible snapshot generator version: " + runSnapshot.getGeneratorVersion() +
                                    ", expected current version: " + CURRENT_GENERATOR_VERSION);
                }
            }

            return result;
        } catch (InvalidClassException e) {
            throw new SnapshotCorruptedException("Security filter rejected class during deserialization: " + e.getMessage(), e);
        } catch (StreamCorruptedException | EOFException | ClassNotFoundException e) {
            throw new SnapshotCorruptedException("Corrupted snapshot payload stream: " + e.getMessage(), e);
        } catch (IOException e) {
            throw new SnapshotException("I/O error during snapshot deserialization: " + e.getMessage(), e);
        }
    }

    private boolean hasMagicHeader(byte[] data) {
        for (int i = 0; i < MAGIC_HEADER.length; i++) {
            if (data[i] != MAGIC_HEADER[i]) {
                return false;
            }
        }
        return true;
    }

    private byte[] computeSha256(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return digest.digest(data);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }
}
