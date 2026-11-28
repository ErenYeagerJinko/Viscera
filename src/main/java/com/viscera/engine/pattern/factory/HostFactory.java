package com.viscera.engine.pattern.factory;

import com.viscera.engine.model.BatHost;
import com.viscera.engine.model.DiverHost;
import com.viscera.engine.model.GhostHost;
import com.viscera.engine.model.GuardHost;
import com.viscera.engine.model.Host;
import com.viscera.engine.model.MedicHost;
import com.viscera.engine.model.MinerHost;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.ScoutHost;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Objects;

/**
 * Factory Method pattern implementation for instantiating Host organisms.
 * Decouples entity creation from procedural floor generators and API request handlers.
 */
public class HostFactory implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String GUARD = "GUARD";
    public static final String BAT = "BAT";
    public static final String SCOUT = "SCOUT";
    public static final String MEDIC = "MEDIC";
    public static final String DIVER = "DIVER";
    public static final String GHOST = "GHOST";
    public static final String MINER = "MINER";

    public static final List<String> AVAILABLE_TYPES = List.of(GUARD, BAT, SCOUT, MEDIC, DIVER, GHOST, MINER);

    public HostFactory() {
    }

    /**
     * Instantiates a concrete Host entity based on type identifier and coordinate position.
     *
     * @param hostType case-insensitive host type name (Guard, Bat, Scout, Medic)
     * @param pos      initial coordinate location
     * @return initialized concrete Host subclass
     * @throws IllegalArgumentException if hostType is unknown or pos is null
     */
    public Host createHost(String hostType, Position pos) {
        Objects.requireNonNull(pos, "Position must not be null");
        if (hostType == null) {
            throw new IllegalArgumentException("Host type must not be null");
        }

        String normalized = normalizeHostType(hostType);
        return switch (normalized) {
            case GUARD -> new GuardHost(pos);
            case BAT -> new BatHost(pos);
            case SCOUT -> new ScoutHost(pos);
            case MEDIC -> new MedicHost(pos);
            case DIVER -> new DiverHost(pos);
            case GHOST -> new GhostHost(pos);
            case MINER -> new MinerHost(pos);
            default -> throw new IllegalArgumentException("Unknown host type: " + hostType);
        };
    }

    /**
     * Instantiates a concrete Host entity with explicit identifier and home section index.
     *
     * @param hostType         case-insensitive host type name
     * @param id               unique entity ID
     * @param pos              initial coordinate location
     * @param homeSectionIndex partition section where host originates
     * @return initialized concrete Host subclass
     */
    public Host createHost(String hostType, String id, Position pos, int homeSectionIndex) {
        Objects.requireNonNull(pos, "Position must not be null");
        if (hostType == null) {
            throw new IllegalArgumentException("Host type must not be null");
        }
        String entityId = (id != null) ? id : (hostType.toLowerCase() + "_" + System.identityHashCode(pos));

        String normalized = normalizeHostType(hostType);
        return switch (normalized) {
            case GUARD -> new GuardHost(entityId, pos, homeSectionIndex);
            case BAT -> new BatHost(entityId, pos, homeSectionIndex);
            case SCOUT -> new ScoutHost(entityId, pos, homeSectionIndex);
            case MEDIC -> new MedicHost(entityId, pos, homeSectionIndex);
            case DIVER -> new DiverHost(entityId, pos, homeSectionIndex);
            case GHOST -> new GhostHost(entityId, pos, homeSectionIndex);
            case MINER -> new MinerHost(entityId, pos, homeSectionIndex);
            default -> throw new IllegalArgumentException("Unknown host type: " + hostType);
        };
    }

    public static List<String> getAvailableTypes() {
        return AVAILABLE_TYPES;
    }

    public static boolean isValidHostType(String hostType) {
        if (hostType == null) {
            return false;
        }
        String normalized = normalizeHostType(hostType);
        return AVAILABLE_TYPES.contains(normalized);
    }

    private static String normalizeHostType(String hostType) {
        String clean = hostType.trim().toUpperCase();
        return clean.equals(GHOST) ? GHOST : clean.replace("HOST", "").trim();
    }
}
