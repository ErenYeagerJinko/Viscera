package com.viscera.engine.pattern.factory;

import com.viscera.engine.model.DeepWaterHazard;
import com.viscera.engine.model.Hazard;
import com.viscera.engine.model.PoisonGasVentHazard;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.SpikeHazard;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Objects;

/**
 * Factory Method pattern implementation for instantiating terrain Hazards.
 * Decouples hazard creation from procedural dungeon generation and map builders.
 */
public class HazardFactory implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String SPIKES = "SPIKES";
    public static final String POISON_VENT = "POISON_VENT";
    public static final String DEEP_WATER = "DEEP_WATER";

    public static final List<String> AVAILABLE_TYPES = List.of(SPIKES, POISON_VENT, DEEP_WATER);

    public HazardFactory() {
    }

    /**
     * Instantiates a concrete Hazard entity based on type identifier and coordinate position.
     *
     * @param hazardType case-insensitive hazard type name (Spikes, Poison_Vent, Deep_Water)
     * @param pos        initial coordinate location
     * @return initialized concrete Hazard subclass
     * @throws IllegalArgumentException if hazardType is unknown or pos is null
     */
    public Hazard createHazard(String hazardType, Position pos) {
        Objects.requireNonNull(pos, "Position must not be null");
        if (hazardType == null) {
            throw new IllegalArgumentException("Hazard type must not be null");
        }

        String normalized = normalizeHazardType(hazardType);
        return switch (normalized) {
            case SPIKES -> new SpikeHazard(pos);
            case POISON_VENT -> new PoisonGasVentHazard(pos);
            case DEEP_WATER -> new DeepWaterHazard(pos);
            default -> throw new IllegalArgumentException("Unknown hazard type: " + hazardType);
        };
    }

    /**
     * Instantiates a concrete Hazard entity with explicit identifier and coordinate position.
     *
     * @param hazardType case-insensitive hazard type name
     * @param id         unique entity ID
     * @param pos        initial coordinate location
     * @return initialized concrete Hazard subclass
     */
    public Hazard createHazard(String hazardType, String id, Position pos) {
        Objects.requireNonNull(pos, "Position must not be null");
        if (hazardType == null) {
            throw new IllegalArgumentException("Hazard type must not be null");
        }
        String entityId = (id != null) ? id : (hazardType.toLowerCase() + "_" + System.identityHashCode(pos));

        String normalized = normalizeHazardType(hazardType);
        return switch (normalized) {
            case SPIKES -> new SpikeHazard(entityId, pos);
            case POISON_VENT -> new PoisonGasVentHazard(entityId, pos);
            case DEEP_WATER -> new DeepWaterHazard(entityId, pos);
            default -> throw new IllegalArgumentException("Unknown hazard type: " + hazardType);
        };
    }

    private static String normalizeHazardType(String type) {
        String clean = type.trim().toUpperCase()
                .replace("HAZARD", "")
                .replace("TRAP", "")
                .replace(" ", "_")
                .replace("-", "_");
        if (clean.endsWith("_")) {
            clean = clean.substring(0, clean.length() - 1);
        }
        if ("SPIKE".equals(clean)) {
            return SPIKES;
        }
        if ("POISON".equals(clean) || "GAS_VENT".equals(clean) || "POISON_GAS_VENT".equals(clean)) {
            return POISON_VENT;
        }
        if ("WATER".equals(clean)) {
            return DEEP_WATER;
        }
        return clean;
    }

    public static List<String> getAvailableTypes() {
        return AVAILABLE_TYPES;
    }

    public static boolean isValidHazardType(String hazardType) {
        if (hazardType == null) {
            return false;
        }
        String normalized = normalizeHazardType(hazardType);
        return AVAILABLE_TYPES.contains(normalized);
    }
}
