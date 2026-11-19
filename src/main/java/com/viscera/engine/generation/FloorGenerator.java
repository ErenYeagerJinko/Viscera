package com.viscera.engine.generation;

import com.viscera.engine.model.Direction;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.Section;
import com.viscera.engine.model.Tile;
import com.viscera.engine.model.TileType;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

/**
 * Procedural dungeon floor generator driven by a deterministic 64-bit seed.
 * Generates room-and-corridor layouts, partitions floors into 4 sections,
 * guarantees BFS reachability between start and exit, places hazard tiles
 * within budget limits, and computes par turn targets.
 */
public class FloorGenerator implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final int MIN_WIDTH = 36;
    public static final int MAX_WIDTH = 52;
    public static final int MIN_HEIGHT = 24;
    public static final int MAX_HEIGHT = 36;

    private final SeededRandom random;
    private final SectionGenerator sectionGenerator;
    private BudgetManager budgetManager;

    public FloorGenerator(long seed) {
        this.random = new SeededRandom(seed);
        this.sectionGenerator = new SectionGenerator(this.random);
    }

    public SeededRandom getRandom() {
        return random;
    }

    public SectionGenerator getSectionGenerator() {
        return sectionGenerator;
    }

    public BudgetManager getBudgetManager() {
        return budgetManager;
    }

    /**
     * Generates a fully populated Floor instance for the specified floor depth.
     *
     * @param floorNumber 1-based floor level (1 to 6)
     * @return fully validated, connected Floor instance
     */
    public Floor generateFloor(int floorNumber) {
        this.budgetManager = new BudgetManager(floorNumber);

        // 1. Calculate floor dimensions scaling with floor depth
        int width = Math.min(MAX_WIDTH, MIN_WIDTH + (floorNumber - 1) * 3);
        int height = Math.min(MAX_HEIGHT, MIN_HEIGHT + (floorNumber - 1) * 2);

        Floor floor = new Floor(floorNumber, width, height);

        // 2. Initialize matrix with WALL tiles
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                floor.setTile(x, y, new Tile(new Position(x, y), TileType.WALL));
            }
        }

        // 3. Partition into 4 topological sections
        List<Section> sections = sectionGenerator.partitionFloor(floorNumber, width, height);
        for (Section sec : sections) {
            floor.addSection(sec);
        }

        // 4. Carve rooms within each section
        List<Position> roomCenters = new ArrayList<>();
        for (Section sec : sections) {
            carveRoomsInSection(floor, sec, roomCenters);
        }

        // 5. Connect room centers via corridors
        for (int i = 0; i < roomCenters.size() - 1; i++) {
            carveCorridor(floor, roomCenters.get(i), roomCenters.get(i + 1));
        }

        // 6. Establish Start Position (Section 0) and Exit Position (Section 3)
        Section entranceSection = sections.get(0);
        Section exitSection = sections.get(sections.size() - 1);

        Position startPos = findWalkableTileInSection(floor, entranceSection);
        Position exitPos = findWalkableTileInSection(floor, exitSection);

        // Fallbacks if no room was carved in boundary sections
        if (startPos == null) {
            startPos = new Position(entranceSection.getStartX() + 1, entranceSection.getStartY() + 1);
            floor.setTile(startPos, new Tile(startPos, TileType.FLOOR));
        }
        if (exitPos == null) {
            exitPos = new Position(exitSection.getEndX() - 2, exitSection.getEndY() - 2);
            floor.setTile(exitPos, new Tile(exitPos, TileType.FLOOR));
        }

        floor.setStartPosition(startPos);
        floor.setExitPosition(exitPos);
        floor.setTile(exitPos, new Tile(exitPos, TileType.EXIT_DOOR));

        // 7. Guarantee BFS reachability between start and exit
        int shortestPath = calculateShortestPath(floor, startPos, exitPos);
        if (shortestPath < 0) {
            carveCorridor(floor, startPos, exitPos);
            shortestPath = calculateShortestPath(floor, startPos, exitPos);
        }

        // 8. Set par turns (1.5x shortest path or base turn allotment)
        int calculatedPar = (shortestPath > 0) ? (int) (shortestPath * 1.5) : (width + height);
        floor.setParTurns(Math.max(25, calculatedPar));

        // 9. Scatter environmental hazards according to hazard budget
        placeHazardTiles(floor, sections, startPos, exitPos);

        return floor;
    }

    private void carveRoomsInSection(Floor floor, Section sec, List<Position> roomCenters) {
        int roomWidth = Math.max(3, Math.min(sec.getWidth() - 2, 4 + random.nextInt(4)));
        int roomHeight = Math.max(3, Math.min(sec.getHeight() - 2, 4 + random.nextInt(3)));

        int rx = sec.getStartX() + 1 + (sec.getWidth() - roomWidth - 2 > 0 ? random.nextInt(sec.getWidth() - roomWidth - 2) : 0);
        int ry = sec.getStartY() + 1 + (sec.getHeight() - roomHeight - 2 > 0 ? random.nextInt(sec.getHeight() - roomHeight - 2) : 0);

        for (int y = ry; y < ry + roomHeight && y < floor.getHeight() - 1; y++) {
            for (int x = rx; x < rx + roomWidth && x < floor.getWidth() - 1; x++) {
                floor.setTile(x, y, new Tile(new Position(x, y), TileType.FLOOR));
            }
        }

        roomCenters.add(new Position(rx + roomWidth / 2, ry + roomHeight / 2));
    }

    private void carveCorridor(Floor floor, Position from, Position to) {
        int cx = from.getX();
        int cy = from.getY();

        // Horizontal leg
        while (cx != to.getX()) {
            floor.setTile(cx, cy, new Tile(new Position(cx, cy), TileType.FLOOR));
            cx += (to.getX() > cx) ? 1 : -1;
        }

        // Vertical leg
        while (cy != to.getY()) {
            floor.setTile(cx, cy, new Tile(new Position(cx, cy), TileType.FLOOR));
            cy += (to.getY() > cy) ? 1 : -1;
        }
        floor.setTile(cx, cy, new Tile(new Position(cx, cy), TileType.FLOOR));
    }

    private Position findWalkableTileInSection(Floor floor, Section sec) {
        List<Position> walkable = new ArrayList<>();
        for (int y = sec.getStartY() + 1; y < sec.getEndY() - 1; y++) {
            for (int x = sec.getStartX() + 1; x < sec.getEndX() - 1; x++) {
                Tile tile = floor.getTile(x, y);
                if (tile != null && tile.getActualType().isPassable()) {
                    walkable.add(tile.getPosition());
                }
            }
        }
        if (walkable.isEmpty()) {
            return null;
        }
        return walkable.get(random.nextInt(walkable.size()));
    }

    public int calculateShortestPath(Floor floor, Position start, Position goal) {
        if (start.equals(goal)) {
            return 0;
        }

        Queue<Position> queue = new ArrayDeque<>();
        Map<Position, Integer> distances = new HashMap<>();
        Set<Position> visited = new HashSet<>();

        queue.add(start);
        distances.put(start, 0);
        visited.add(start);

        while (!queue.isEmpty()) {
            Position current = queue.poll();
            int currentDist = distances.get(current);

            if (current.equals(goal)) {
                return currentDist;
            }

            for (Direction dir : Direction.values()) {
                if (dir == Direction.NONE) continue;
                Position next = current.add(dir);
                if (floor.inBounds(next) && !visited.contains(next)) {
                    Tile tile = floor.getTile(next);
                    if (tile != null && (tile.getActualType().isPassable() || next.equals(goal))) {
                        visited.add(next);
                        distances.put(next, currentDist + 1);
                        queue.add(next);
                    }
                }
            }
        }
        return -1; // Unreachable
    }

    private void placeHazardTiles(Floor floor, List<Section> sections, Position start, Position exit) {
        if (budgetManager == null) return;

        TileType[] hazardTypes = {TileType.SPIKES, TileType.POISON_VENT, TileType.DEEP_WATER};
        int costPerHazard = 15;

        for (int y = 1; y < floor.getHeight() - 1; y++) {
            for (int x = 1; x < floor.getWidth() - 1; x++) {
                Position pos = new Position(x, y);
                if (pos.equals(start) || pos.equals(exit)) continue;

                Tile tile = floor.getTile(pos);
                if (tile != null && tile.getActualType() == TileType.FLOOR) {
                    if (budgetManager.canAffordHazard(costPerHazard) && random.nextFloat() < 0.08f) {
                        TileType chosenHazard = hazardTypes[random.nextInt(hazardTypes.length)];
                        floor.setTile(pos, new Tile(pos, chosenHazard));
                        budgetManager.spendHazardBudget(costPerHazard);
                    }
                }
            }
        }
    }
}
