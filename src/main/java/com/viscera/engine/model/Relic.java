package com.viscera.engine.model;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

/**
 * Bio-mechanical relic discovered during an expedition.
 * Modifies player stats, abilities, or scoring parameters.
 */
public class Relic implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String name;
    private final RelicType type;
    private final String description;
    private final int modifierValue;

    public Relic(RelicType type) {
        this(
                Objects.requireNonNull(type, "type must not be null").name().toLowerCase() + "_" + System.identityHashCode(type),
                type.getDisplayName(),
                type,
                type.getDescription(),
                type.getDefaultModifierValue()
        );
    }

    public Relic(String id, String name, RelicType type, String description, int modifierValue) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.name = Objects.requireNonNull(name, "name must not be null");
        this.type = Objects.requireNonNull(type, "type must not be null");
        this.description = Objects.requireNonNull(description, "description must not be null");
        this.modifierValue = modifierValue;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public RelicType getType() {
        return type;
    }

    public String getDescription() {
        return description;
    }

    public int getModifierValue() {
        return modifierValue;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Relic relic = (Relic) o;
        return Objects.equals(id, relic.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Relic{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", type=" + type +
                ", modifierValue=" + modifierValue +
                '}';
    }
}
