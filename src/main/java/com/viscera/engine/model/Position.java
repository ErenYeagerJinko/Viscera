package com.viscera.engine.model;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

public class Position implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final int x;
    private final int y;

    public Position(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public Position add(Direction dir) {
        if (dir == null) {
            return this;
        }
        return new Position(this.x + dir.getDx(), this.y + dir.getDy());
    }

    public Position add(int dx, int dy) {
        return new Position(this.x + dx, this.y + dy);
    }

    public int manhattanDistance(Position other) {
        if (other == null) {
            return 0;
        }
        return Math.abs(this.x - other.x) + Math.abs(this.y - other.y);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Position position = (Position) o;
        return x == position.x && y == position.y;
    }

    @Override
    public int hashCode() {
        return Objects.hash(x, y);
    }

    @Override
    public String toString() {
        return "(" + x + ", " + y + ")";
    }
}
