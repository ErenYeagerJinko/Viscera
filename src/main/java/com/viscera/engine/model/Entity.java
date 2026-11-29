package com.viscera.engine.model;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

public abstract class Entity implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    protected final String id;
    protected final String name;
    protected Position position;
    protected int currentHp;
    protected int maxHp;
    protected boolean alive;
    protected EntityState currentState = EntityState.IDLE;

    public Entity(String id, String name, Position position, int maxHp) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.name = Objects.requireNonNull(name, "name must not be null");
        this.position = Objects.requireNonNull(position, "position must not be null");
        this.maxHp = Math.max(1, maxHp);
        this.currentHp = this.maxHp;
        this.alive = true;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Position getPosition() {
        return position;
    }

    public void setPosition(Position position) {
        this.position = Objects.requireNonNull(position, "position must not be null");
    }

    public int getCurrentHp() {
        return currentHp;
    }

    public void setCurrentHp(int currentHp) {
        this.currentHp = Math.clamp(currentHp, 0, maxHp);
        if (this.currentHp == 0) {
            this.alive = false;
        }
    }

    public int getMaxHp() {
        return maxHp;
    }

    public void setMaxHp(int maxHp) {
        this.maxHp = Math.max(1, maxHp);
        if (this.currentHp > this.maxHp) {
            this.currentHp = this.maxHp;
        }
    }

    public boolean isAlive() {
        return alive;
    }

    public void setAlive(boolean alive) {
        this.alive = alive;
    }

    public EntityState getCurrentState() {
        return currentState != null ? currentState : EntityState.IDLE;
    }

    public void setCurrentState(EntityState currentState) {
        this.currentState = (currentState != null) ? currentState : EntityState.IDLE;
    }

    public void takeDamage(int amount) {
        if (amount <= 0 || !alive) {
            return;
        }
        this.currentHp -= amount;
        if (this.currentHp <= 0) {
            this.currentHp = 0;
            this.alive = false;
        }
    }

    public void heal(int amount) {
        if (amount <= 0 || !alive) {
            return;
        }
        this.currentHp = Math.min(this.maxHp, this.currentHp + amount);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Entity entity = (Entity) o;
        return id.equals(entity.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", pos=" + position +
                ", hp=" + currentHp + "/" + maxHp +
                ", alive=" + alive +
                '}';
    }
}
