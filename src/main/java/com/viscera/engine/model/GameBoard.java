package com.viscera.engine.model;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class GameBoard implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private Floor currentFloor;
    private final List<Entity> entities;

    public GameBoard(Floor floor) {
        this.currentFloor = Objects.requireNonNull(floor, "Floor must not be null");
        this.entities = new ArrayList<>();
    }

    public Floor getCurrentFloor() {
        return currentFloor;
    }

    public void setCurrentFloor(Floor currentFloor) {
        this.currentFloor = Objects.requireNonNull(currentFloor, "Floor must not be null");
    }

    public List<Entity> getEntities() {
        return Collections.unmodifiableList(entities);
    }

    public void addEntity(Entity entity) {
        if (entity != null && !entities.contains(entity)) {
            entities.add(entity);
        }
    }

    public void removeEntity(Entity entity) {
        if (entity != null) {
            entities.remove(entity);
        }
    }

    public Optional<Entity> getEntityAt(Position pos) {
        if (pos == null) {
            return Optional.empty();
        }
        for (Entity e : entities) {
            if (pos.equals(e.getPosition())) {
                return Optional.of(e);
            }
        }
        return Optional.empty();
    }

    @SuppressWarnings("unchecked")
    public <T extends Entity> List<T> getEntitiesOfType(Class<T> type) {
        if (type == null) {
            return Collections.emptyList();
        }
        List<T> result = new ArrayList<>();
        for (Entity e : entities) {
            if (type.isInstance(e)) {
                result.add((T) e);
            }
        }
        return result;
    }

    public boolean isOccupied(Position pos) {
        return getEntityAt(pos).isPresent();
    }

    public void clearEntities() {
        entities.clear();
    }
}
