package com.viscera.engine.pattern.builder;

import com.viscera.engine.model.Enemy;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Hazard;
import com.viscera.engine.model.Host;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.Section;
import com.viscera.engine.model.Tile;
import com.viscera.engine.model.TileType;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Builder pattern implementation for procedural and deterministic assembly of Floor layouts.
 * Follows the step-by-step assembly lifecycle:
 * setLayout() -> partitionSections() -> placeHosts() -> placeEnemies() -> placeHazards() -> build().
 */
public class FloorBuilder implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final int floorNumber;
    private final int width;
    private final int height;

    private final TileType[][] layout;
    private final List<Section> sections;
    private final List<Host> hosts;
    private final List<Enemy> enemies;
    private final List<Hazard> hazards;

    private Position startPosition;
    private Position exitPosition;
    private int parTurns;

    public FloorBuilder(int floorNumber, int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Floor dimensions must be positive: " + width + "x" + height);
        }
        this.floorNumber = Math.max(1, floorNumber);
        this.width = width;
        this.height = height;

        this.layout = new TileType[height][width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                this.layout[y][x] = TileType.EMPTY;
            }
        }

        this.sections = new ArrayList<>();
        this.hosts = new ArrayList<>();
        this.enemies = new ArrayList<>();
        this.hazards = new ArrayList<>();
        this.startPosition = null;
        this.exitPosition = null;
        this.parTurns = 0;
    }

    public FloorBuilder setLayout(TileType[][] layoutGrid) {
        if (layoutGrid != null) {
            for (int y = 0; y < Math.min(height, layoutGrid.length); y++) {
                for (int x = 0; x < Math.min(width, layoutGrid[y].length); x++) {
                    if (layoutGrid[y][x] != null) {
                        this.layout[y][x] = layoutGrid[y][x];
                    }
                }
            }
        }
        return this;
    }

    public FloorBuilder setTile(int x, int y, TileType type) {
        if (x >= 0 && x < width && y >= 0 && y < height && type != null) {
            this.layout[y][x] = type;
        }
        return this;
    }

    public FloorBuilder setTile(Position pos, TileType type) {
        if (pos != null) {
            setTile(pos.getX(), pos.getY(), type);
        }
        return this;
    }

    public FloorBuilder setStartPosition(Position startPosition) {
        this.startPosition = startPosition;
        return this;
    }

    public FloorBuilder setExitPosition(Position exitPosition) {
        this.exitPosition = exitPosition;
        if (exitPosition != null) {
            setTile(exitPosition, TileType.EXIT_DOOR);
        }
        return this;
    }

    public FloorBuilder setParTurns(int parTurns) {
        this.parTurns = Math.max(0, parTurns);
        return this;
    }

    public FloorBuilder partitionSections(List<Section> sectionsList) {
        if (sectionsList != null) {
            for (Section section : sectionsList) {
                addSection(section);
            }
        }
        return this;
    }

    public FloorBuilder addSection(Section section) {
        if (section != null && !this.sections.contains(section)) {
            this.sections.add(section);
        }
        return this;
    }

    public FloorBuilder placeHost(Host host) {
        if (host != null && !this.hosts.contains(host)) {
            this.hosts.add(host);
        }
        return this;
    }

    public FloorBuilder placeHosts(List<Host> hostList) {
        if (hostList != null) {
            for (Host host : hostList) {
                placeHost(host);
            }
        }
        return this;
    }

    public FloorBuilder placeEnemy(Enemy enemy) {
        if (enemy != null && !this.enemies.contains(enemy)) {
            this.enemies.add(enemy);
        }
        return this;
    }

    public FloorBuilder placeEnemies(List<Enemy> enemyList) {
        if (enemyList != null) {
            for (Enemy enemy : enemyList) {
                placeEnemy(enemy);
            }
        }
        return this;
    }

    public FloorBuilder placeHazard(Hazard hazard) {
        if (hazard != null && !this.hazards.contains(hazard)) {
            this.hazards.add(hazard);
        }
        return this;
    }

    public FloorBuilder placeHazards(List<Hazard> hazardList) {
        if (hazardList != null) {
            for (Hazard hazard : hazardList) {
                placeHazard(hazard);
            }
        }
        return this;
    }

    public Floor build() {
        Floor floor = new Floor(floorNumber, width, height);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                floor.setTile(x, y, new Tile(new Position(x, y), layout[y][x]));
            }
        }

        for (Section section : sections) {
            floor.addSection(section);
        }

        if (startPosition != null) {
            floor.setStartPosition(startPosition);
        }
        if (exitPosition != null) {
            floor.setExitPosition(exitPosition);
        }
        floor.setParTurns(parTurns);

        return floor;
    }

    public GameBoard buildBoard() {
        Floor floor = build();
        GameBoard board = new GameBoard(floor);

        for (Host host : hosts) {
            board.addEntity(host);
        }
        for (Enemy enemy : enemies) {
            board.addEntity(enemy);
        }
        for (Hazard hazard : hazards) {
            board.addEntity(hazard);
        }

        return board;
    }

    public List<Host> getPlacedHosts() {
        return Collections.unmodifiableList(hosts);
    }

    public List<Enemy> getPlacedEnemies() {
        return Collections.unmodifiableList(enemies);
    }

    public List<Hazard> getPlacedHazards() {
        return Collections.unmodifiableList(hazards);
    }
}
