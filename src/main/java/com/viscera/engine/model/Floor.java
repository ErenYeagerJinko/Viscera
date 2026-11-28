package com.viscera.engine.model;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class Floor implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final int floorNumber;
    private final int width;
    private final int height;
    private final Tile[][] tiles;
    private final List<Section> sections;
    private Position startPosition;
    private Position exitPosition;
    private int parTurns;
    private String theme;

    public Floor(int floorNumber, int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Floor dimensions must be positive: " + width + "x" + height);
        }
        this.floorNumber = floorNumber;
        this.width = width;
        this.height = height;
        this.tiles = new Tile[height][width];
        this.sections = new ArrayList<>();
        this.parTurns = 0;
        this.theme = defaultThemeForFloor(floorNumber);

        // Initialize default empty tiles
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                tiles[y][x] = new Tile(new Position(x, y), TileType.EMPTY);
            }
        }
    }

    public boolean inBounds(Position pos) {
        if (pos == null) {
            return false;
        }
        return inBounds(pos.getX(), pos.getY());
    }

    public boolean inBounds(int x, int y) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }

    public Tile getTile(Position pos) {
        if (pos == null) {
            return null;
        }
        return getTile(pos.getX(), pos.getY());
    }

    public Tile getTile(int x, int y) {
        if (!inBounds(x, y)) {
            return null;
        }
        return tiles[y][x];
    }

    public void setTile(Position pos, Tile tile) {
        if (pos == null) {
            return;
        }
        setTile(pos.getX(), pos.getY(), tile);
    }

    public void setTile(int x, int y, Tile tile) {
        if (inBounds(x, y) && tile != null) {
            tiles[y][x] = tile;
        }
    }

    public void addSection(Section section) {
        if (section != null && !sections.contains(section)) {
            sections.add(section);
        }
    }

    public List<Section> getSections() {
        return Collections.unmodifiableList(sections);
    }

    public String getTheme() {
        return theme != null ? theme : defaultThemeForFloor(floorNumber);
    }

    public void setTheme(String theme) {
        this.theme = theme;
    }

    public static String defaultThemeForFloor(int floorNumber) {
        return switch (floorNumber) {
            case 1 -> "hospital";
            case 2 -> "factory";
            case 3 -> "forest";
            case 4 -> "monster_home";
            default -> "boss_floor";
        };
    }

    public Optional<Section> getSectionForPosition(Position pos) {
        if (pos == null) {
            return Optional.empty();
        }
        for (Section section : sections) {
            if (section.contains(pos)) {
                return Optional.of(section);
            }
        }
        return Optional.empty();
    }

    public Position getStartPosition() {
        return startPosition;
    }

    public void setStartPosition(Position startPosition) {
        this.startPosition = startPosition;
    }

    public Position getExitPosition() {
        return exitPosition;
    }

    public void setExitPosition(Position exitPosition) {
        this.exitPosition = exitPosition;
    }

    public int getParTurns() {
        return parTurns;
    }

    public void setParTurns(int parTurns) {
        this.parTurns = parTurns;
    }

    public int getFloorNumber() {
        return floorNumber;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public Tile[][] getTiles() {
        return tiles;
    }
}
