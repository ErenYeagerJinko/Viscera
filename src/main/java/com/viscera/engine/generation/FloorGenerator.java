package com.viscera.engine.generation;

import com.viscera.engine.model.Direction;
import com.viscera.engine.model.Enemy;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Hazard;
import com.viscera.engine.model.Host;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.Section;
import com.viscera.engine.model.Tile;
import com.viscera.engine.model.TileType;
import com.viscera.engine.pattern.factory.EnemyFactory;
import com.viscera.engine.pattern.factory.HazardFactory;
import com.viscera.engine.pattern.factory.HostFactory;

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

    public static final int MIN_WIDTH = 42;
    public static final int MAX_WIDTH = 58;
    public static final int MIN_HEIGHT = 28;
    public static final int MAX_HEIGHT = 40;

    private final SeededRandom random;
    private final SectionGenerator sectionGenerator;
    private final HostFactory hostFactory;
    private final EnemyFactory enemyFactory;
    private final HazardFactory hazardFactory;
    private final List<Host> generatedHosts;
    private final List<Enemy> generatedEnemies;
    private final List<Hazard> generatedHazards;
    private BudgetManager budgetManager;

    public FloorGenerator(long seed) {
        this.random = new SeededRandom(seed);
        this.sectionGenerator = new SectionGenerator(this.random);
        this.hostFactory = new HostFactory();
        this.enemyFactory = new EnemyFactory();
        this.hazardFactory = new HazardFactory();
        this.generatedHosts = new ArrayList<>();
        this.generatedEnemies = new ArrayList<>();
        this.generatedHazards = new ArrayList<>();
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
        this.generatedHosts.clear();
        this.generatedEnemies.clear();
        this.generatedHazards.clear();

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

        // 5. Connect room centers via multi-turn corridors and add a cross-loop for exploration
        for (int i = 0; i < roomCenters.size() - 1; i++) {
            carveCorridor(floor, roomCenters.get(i), roomCenters.get(i + 1));
        }
        if (roomCenters.size() >= 4) {
            carveCorridor(floor, roomCenters.get(0), roomCenters.get(roomCenters.size() / 2));
        }

        // 6. Establish Start Position (random section) and Exit Position (2+ sections away, farther on larger floors)
        int startSecIdx = random.nextInt(sections.size());
        Section entranceSection = sections.get(startSecIdx);
        Section exitSection = selectFarthestSection(sections, startSecIdx);
        entranceSection.setPreviewDurationSeconds(sectionGenerator.calculatePreviewTime(0));
        exitSection.setPreviewDurationSeconds(sectionGenerator.calculatePreviewTime(sections.size() - 1));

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
        List<Position> bfsPath = findShortestPath(floor, startPos, exitPos);
        if (bfsPath.isEmpty()) {
            carveCorridor(floor, startPos, exitPos);
            bfsPath = findShortestPath(floor, startPos, exitPos);
        }
        int shortestPath = bfsPath.isEmpty() ? -1 : bfsPath.size() - 1;

        // 8. Par = BFS shortest path x 1.4, rounded up (GDD 3.8)
        int calculatedPar = (shortestPath > 0) ? (int) Math.ceil(shortestPath * 1.4) : (width + height);
        floor.setParTurns(calculatedPar);

        // 9. Scatter environmental hazards according to hazard budget
        placeHazardTiles(floor, sections, startPos, exitPos);

        // 10. Place unpossessed hosts (1 to 2 per section) for body jumping
        placeUnpossessedHosts(floor, sections, startPos, exitPos, bfsPath);

        // 11. Spend threat budget on enemies across sections
        placeEnemies(floor, sections, startPos, exitPos);

        return floor;
    }

    private void carveRoomsInSection(Floor floor, Section sec, List<Position> roomCenters) {
        // Main chamber with spacious area for entities (~35% more explorable floor space)
        int w1 = Math.max(6, Math.min(sec.getWidth() - 2, 6 + random.nextInt(Math.max(1, (sec.getWidth() * 2) / 5))));
        int h1 = Math.max(5, Math.min(sec.getHeight() - 2, 5 + random.nextInt(Math.max(1, (sec.getHeight() * 2) / 5))));

        int rx1 = sec.getStartX() + 1 + (sec.getWidth() - w1 - 2 > 0 ? random.nextInt(sec.getWidth() - w1 - 2) : 0);
        int ry1 = sec.getStartY() + 1 + (sec.getHeight() - h1 - 2 > 0 ? random.nextInt(sec.getHeight() - h1 - 2) : 0);

        carveRect(floor, rx1, ry1, w1, h1);

        Position c1 = new Position(rx1 + w1 / 2, ry1 + h1 / 2);
        roomCenters.add(c1);

        // Secondary chamber if section has ample room, guaranteeing enough walkable tiles
        if (sec.getWidth() >= 11 && sec.getHeight() >= 8) {
            int w2 = Math.max(5, Math.min(sec.getWidth() - 2, 5 + random.nextInt(4)));
            int h2 = Math.max(4, Math.min(sec.getHeight() - 2, 4 + random.nextInt(3)));
            int rx2 = sec.getStartX() + 1 + (sec.getWidth() - w2 - 2 > 0 ? random.nextInt(sec.getWidth() - w2 - 2) : 0);
            int ry2 = sec.getStartY() + 1 + (sec.getHeight() - h2 - 2 > 0 ? random.nextInt(sec.getHeight() - h2 - 2) : 0);

            carveRect(floor, rx2, ry2, w2, h2);

            Position c2 = new Position(rx2 + w2 / 2, ry2 + h2 / 2);
            carveCorridor(floor, c1, c2);
            roomCenters.add(c2);

            // Extra side alcove in larger sections to reduce dead walls and add turns
            if (sec.getWidth() >= 15 && sec.getHeight() >= 10) {
                int w3 = Math.max(3, Math.min(sec.getWidth() - 2, 3 + random.nextInt(3)));
                int h3 = Math.max(3, Math.min(sec.getHeight() - 2, 3 + random.nextInt(2)));
                int rx3 = sec.getStartX() + 1 + (sec.getWidth() - w3 - 2 > 0 ? random.nextInt(sec.getWidth() - w3 - 2) : 0);
                int ry3 = sec.getStartY() + 1 + (sec.getHeight() - h3 - 2 > 0 ? random.nextInt(sec.getHeight() - h3 - 2) : 0);

                carveRect(floor, rx3, ry3, w3, h3);

                Position c3 = new Position(rx3 + w3 / 2, ry3 + h3 / 2);
                carveCorridor(floor, c2, c3);
                roomCenters.add(c3);
            }
        }
    }

    private void carveRect(Floor floor, int rx, int ry, int w, int h) {
        for (int y = ry; y < ry + h && y < floor.getHeight() - 1; y++) {
            for (int x = rx; x < rx + w && x < floor.getWidth() - 1; x++) {
                floor.setTile(x, y, new Tile(new Position(x, y), TileType.FLOOR));
            }
        }
    }

    private void carveCorridor(Floor floor, Position from, Position to) {
        int cx = from.getX();
        int cy = from.getY();
        int dx = Math.abs(to.getX() - cx);
        int dy = Math.abs(to.getY() - cy);

        // Introduce an extra turn (Z-bend) on longer corridors for more varied paths and corners
        if (dx >= 4 && dy >= 4) {
            int midX = cx + ((to.getX() > cx) ? dx / 2 : -(dx / 2));
            int midY = cy + ((to.getY() > cy) ? dy / 2 : -(dy / 2));
            carveStraightSegment(floor, cx, cy, midX, cy);
            carveStraightSegment(floor, midX, cy, midX, midY);
            carveStraightSegment(floor, midX, midY, to.getX(), midY);
            carveStraightSegment(floor, to.getX(), midY, to.getX(), to.getY());
            return;
        }

        // Alternate turn direction so corridors don't all bend the same way
        if (random.nextBoolean()) {
            carveStraightSegment(floor, cx, cy, to.getX(), cy);
            carveStraightSegment(floor, to.getX(), cy, to.getX(), to.getY());
        } else {
            carveStraightSegment(floor, cx, cy, cx, to.getY());
            carveStraightSegment(floor, cx, to.getY(), to.getX(), to.getY());
        }
    }

    private void carveStraightSegment(Floor floor, int x0, int y0, int x1, int y1) {
        int cx = x0;
        int cy = y0;
        while (cx != x1) {
            floor.setTile(cx, cy, new Tile(new Position(cx, cy), TileType.FLOOR));
            cx += (x1 > cx) ? 1 : -1;
        }
        while (cy != y1) {
            floor.setTile(cx, cy, new Tile(new Position(cx, cy), TileType.FLOOR));
            cy += (y1 > cy) ? 1 : -1;
        }
        floor.setTile(cx, cy, new Tile(new Position(cx, cy), TileType.FLOOR));
    }

    private Section selectFarthestSection(List<Section> sections, int startSecIdx) {
        int cols = Math.max(2, sections.size() / 2);
        int startRow = startSecIdx / cols;
        int startCol = startSecIdx % cols;

        int bestDist = -1;
        List<Section> best = new ArrayList<>();
        for (int i = 0; i < sections.size(); i++) {
            if (i == startSecIdx) continue;
            int row = i / cols;
            int col = i % cols;
            int dist = Math.abs(row - startRow) + Math.abs(col - startCol);
            if (dist > bestDist) {
                bestDist = dist;
                best.clear();
                best.add(sections.get(i));
            } else if (dist == bestDist) {
                best.add(sections.get(i));
            }
        }
        return best.isEmpty() ? sections.get(sections.size() - 1) : best.get(random.nextInt(best.size()));
    }

    private Position findWalkableTileInSection(Floor floor, Section sec) {
        List<Position> walkable = new ArrayList<>();
        int minY = Math.max(1, sec.getStartY());
        int maxY = Math.min(floor.getHeight() - 1, sec.getEndY());
        int minX = Math.max(1, sec.getStartX());
        int maxX = Math.min(floor.getWidth() - 1, sec.getEndX());
        for (int y = minY; y < maxY; y++) {
            for (int x = minX; x < maxX; x++) {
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
        List<Position> path = findShortestPath(floor, start, goal);
        return path.isEmpty() ? -1 : path.size() - 1;
    }

    public List<Position> findShortestPath(Floor floor, Position start, Position goal) {
        if (start.equals(goal)) {
            List<Position> path = new ArrayList<>();
            path.add(start);
            return path;
        }

        Queue<Position> queue = new ArrayDeque<>();
        Map<Position, Position> parentMap = new HashMap<>();
        Set<Position> visited = new HashSet<>();

        queue.add(start);
        visited.add(start);

        boolean found = false;
        while (!queue.isEmpty()) {
            Position current = queue.poll();
            if (current.equals(goal)) {
                found = true;
                break;
            }

            for (Direction dir : Direction.values()) {
                if (dir == Direction.NONE) continue;
                Position next = current.add(dir);
                if (floor.inBounds(next) && !visited.contains(next)) {
                    Tile tile = floor.getTile(next);
                    if (tile != null && (tile.getActualType().isPassable() || next.equals(goal))) {
                        visited.add(next);
                        parentMap.put(next, current);
                        queue.add(next);
                    }
                }
            }
        }

        if (!found) {
            return Collections.emptyList();
        }

        List<Position> path = new ArrayList<>();
        Position curr = goal;
        while (curr != null) {
            path.add(curr);
            curr = parentMap.get(curr);
        }
        Collections.reverse(path);
        return path;
    }

    private void placeHazardTiles(Floor floor, List<Section> sections, Position start, Position exit) {
        if (budgetManager == null) return;

        TileType[] hazardTypes = {TileType.SPIKES, TileType.POISON_VENT, TileType.DEEP_WATER};
        int costPerHazard = 15;
        int placed = 0;
        List<Position> candidates = new ArrayList<>();

        for (int y = 1; y < floor.getHeight() - 1; y++) {
            for (int x = 1; x < floor.getWidth() - 1; x++) {
                Position pos = new Position(x, y);
                if (pos.equals(start) || pos.equals(exit)) continue;

                Tile tile = floor.getTile(pos);
                if (tile != null && tile.getActualType() == TileType.FLOOR) {
                    candidates.add(pos);
                    if (placed < 8 && budgetManager.canAffordHazard(costPerHazard) && random.nextFloat() < 0.09f) {
                        TileType chosenHazard = hazardTypes[random.nextInt(hazardTypes.length)];
                        floor.setTile(pos, new Tile(pos, chosenHazard));
                        generatedHazards.add(hazardFactory.createHazard(chosenHazard.name(),
                                "hazard_f" + floor.getFloorNumber() + "_" + pos.getX() + "_" + pos.getY(), pos));
                        budgetManager.spendHazardBudget(costPerHazard);
                        placed++;
                    }
                }
            }
        }
        // Guarantee a moderate minimum of hazards per floor if budget and floor tiles allow
        while (placed < 4 && !candidates.isEmpty() && budgetManager.canAffordHazard(costPerHazard)) {
            Position pos = candidates.remove(random.nextInt(candidates.size()));
            Tile tile = floor.getTile(pos);
            if (tile != null && tile.getActualType() == TileType.FLOOR) {
                TileType chosenHazard = hazardTypes[random.nextInt(hazardTypes.length)];
                floor.setTile(pos, new Tile(pos, chosenHazard));
                generatedHazards.add(hazardFactory.createHazard(chosenHazard.name(),
                        "hazard_f" + floor.getFloorNumber() + "_" + pos.getX() + "_" + pos.getY(), pos));
                budgetManager.spendHazardBudget(costPerHazard);
                placed++;
            }
        }
    }

    private void placeUnpossessedHosts(Floor floor, List<Section> sections, Position start, Position exit, List<Position> bfsPath) {
        Set<Position> occupied = new HashSet<>();
        occupied.add(start);
        occupied.add(exit);

        for (int y = 0; y < floor.getHeight(); y++) {
            for (int x = 0; x < floor.getWidth(); x++) {
                Tile tile = floor.getTile(x, y);
                if (tile != null && tile.getActualType().isHazard()) {
                    occupied.add(tile.getPosition());
                }
            }
        }

        List<String> allowedHosts = hostsForFloor(floor.getFloorNumber());
        List<String> combatHosts = combatHostsForFloor(floor.getFloorNumber());
        Set<Position> hostPositions = new HashSet<>();

        int startSecIdx = floor.getSectionForPosition(start).map(Section::getSectionIndex).orElse(0);
        int targetHostCount = Math.max(1, sections.size() / 2);

        // Order non-starting sections: sections intersecting bfsPath first, so path-adjacent hosts always land on the route
        List<Section> hostSections = new ArrayList<>();
        List<Section> offPathSections = new ArrayList<>();
        for (Section sec : sections) {
            if (sec.getSectionIndex() == startSecIdx) {
                continue;
            }
            boolean onRoute = bfsPath != null && bfsPath.stream().anyMatch(sec::contains);
            if (onRoute) {
                hostSections.add(sec);
            } else {
                offPathSections.add(sec);
            }
        }
        hostSections.addAll(offPathSections);

        for (Section sec : hostSections) {
            if (generatedHosts.size() >= targetHostCount) {
                break;
            }
            int hostCount = 1;
            boolean isIntermediate = true;

            for (int i = 0; i < hostCount; i++) {
                boolean pathHost = isIntermediate && i == 0;
                String hostType = pathHost
                        ? combatHosts.get(random.nextInt(combatHosts.size()))
                        : allowedHosts.get(random.nextInt(allowedHosts.size()));
                Position pos = null;

                // Path-adjacent host placement: prefer tiles near the BFS path that do not block the route
                if (pathHost && bfsPath != null && !bfsPath.isEmpty()) {
                    pos = findPathAdjacentFloorTile(floor, sec, occupied, hostPositions, bfsPath, start, exit);
                }

                if (pos == null) {
                    pos = findNonBlockingFloorTile(floor, sec, occupied, hostPositions,
                            sec.getSectionIndex() == 0 ? start : null, 2, start, exit);
                }
                if (pos == null) {
                    pos = findUnoccupiedFloorTile(floor, sec, occupied, null, 0);
                }
                if (pos == null) {
                    pos = findAnyUnoccupiedFloorTile(floor, occupied, start);
                }
                if (pos != null) {
                    occupied.add(pos);
                    hostPositions.add(pos);
                    String hostId = "host_f" + floor.getFloorNumber() + "_s" + sec.getSectionIndex() + "_" + i + "_" + random.nextInt(10000);
                    Host host = hostFactory.createHost(hostType, hostId, pos, sec.getSectionIndex());
                    generatedHosts.add(host);
                }
            }
        }
    }

    private Position findPathAdjacentFloorTile(Floor floor, Section sec, Set<Position> occupied,
                                             Set<Position> hostPositions, List<Position> bfsPath,
                                             Position start, Position exit) {
        Position p = findPathAdjacentWithMinGap(floor, sec, occupied, hostPositions, bfsPath, start, exit, 4);
        if (p != null) {
            return p;
        }
        return findPathAdjacentWithMinGap(floor, sec, occupied, hostPositions, bfsPath, start, exit, 2);
    }

    private Position findPathAdjacentWithMinGap(Floor floor, Section sec, Set<Position> occupied,
                                                Set<Position> hostPositions, List<Position> bfsPath,
                                                Position start, Position exit, int minHostGap) {
        if (bfsPath == null || bfsPath.isEmpty()) {
            return null;
        }

        List<Position> nearPath = new ArrayList<>();
        List<Position> onPath = new ArrayList<>();

        int minY = Math.max(1, sec.getStartY());
        int maxY = Math.min(floor.getHeight() - 1, sec.getEndY());
        int minX = Math.max(1, sec.getStartX());
        int maxX = Math.min(floor.getWidth() - 1, sec.getEndX());
        for (int y = minY; y < maxY; y++) {
            for (int x = minX; x < maxX; x++) {
                Position p = new Position(x, y);
                if (occupied.contains(p)) continue;
                Tile tile = floor.getTile(p);
                if (tile == null || tile.getActualType() != TileType.FLOOR) continue;
                if (isTooCloseToAny(p, hostPositions, minHostGap)) continue;

                int minDist = Integer.MAX_VALUE;
                for (Position pathPos : bfsPath) {
                    int d = p.manhattanDistance(pathPos);
                    if (d < minDist) {
                        minDist = d;
                        if (minDist == 0) break;
                    }
                }

                if (minDist >= 1 && minDist <= 2) {
                    nearPath.add(p);
                } else if (minDist == 0 && !blocksPath(floor, start, exit, hostPositions, p)) {
                    onPath.add(p);
                }
            }
        }

        if (!nearPath.isEmpty()) {
            return nearPath.get(random.nextInt(nearPath.size()));
        }
        if (!onPath.isEmpty()) {
            return onPath.get(random.nextInt(onPath.size()));
        }
        return null;
    }

    private Position findNonBlockingFloorTile(Floor floor, Section sec, Set<Position> occupied,
                                            Set<Position> hostPositions, Position avoidNear, int minDistance,
                                            Position start, Position exit) {
        List<Position> candidates = new ArrayList<>();
        int minY = Math.max(1, sec.getStartY());
        int maxY = Math.min(floor.getHeight() - 1, sec.getEndY());
        int minX = Math.max(1, sec.getStartX());
        int maxX = Math.min(floor.getWidth() - 1, sec.getEndX());
        for (int y = minY; y < maxY; y++) {
            for (int x = minX; x < maxX; x++) {
                Position p = new Position(x, y);
                if (occupied.contains(p)) continue;
                Tile tile = floor.getTile(p);
                if (tile == null || tile.getActualType() != TileType.FLOOR) continue;
                if (avoidNear != null && p.manhattanDistance(avoidNear) < minDistance) continue;
                if (isTooCloseToAny(p, hostPositions, 4)) continue;
                if (!blocksPath(floor, start, exit, hostPositions, p)) {
                    candidates.add(p);
                }
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }
        return candidates.get(random.nextInt(candidates.size()));
    }

    private static boolean isTooCloseToAny(Position p, Set<Position> existing, int minDistance) {
        for (Position other : existing) {
            if (p.manhattanDistance(other) < minDistance) {
                return true;
            }
        }
        return false;
    }

    private boolean blocksPath(Floor floor, Position start, Position exit, Set<Position> blocked, Position extra) {
        if (start == null || exit == null) {
            return false;
        }
        Queue<Position> queue = new ArrayDeque<>();
        Set<Position> visited = new HashSet<>(blocked);
        if (extra != null) {
            visited.add(extra);
        }
        if (visited.contains(start)) {
            return true;
        }
        queue.add(start);
        visited.add(start);
        while (!queue.isEmpty()) {
            Position current = queue.poll();
            if (current.equals(exit)) {
                return false;
            }
            for (Direction dir : Direction.values()) {
                if (dir == Direction.NONE) continue;
                Position next = current.add(dir);
                if (floor.inBounds(next) && !visited.contains(next)) {
                    Tile tile = floor.getTile(next);
                    if (tile != null && (tile.getActualType().isPassable() || next.equals(exit))) {
                        visited.add(next);
                        queue.add(next);
                    }
                }
            }
        }
        return true;
    }

    private void placeEnemies(Floor floor, List<Section> sections, Position start, Position exit) {
        if (budgetManager == null || sections.isEmpty()) return;

        Set<Position> occupied = new HashSet<>();
        occupied.add(start);
        occupied.add(exit);

        for (Host host : generatedHosts) {
            occupied.add(host.getPosition());
        }
        for (int y = 0; y < floor.getHeight(); y++) {
            for (int x = 0; x < floor.getWidth(); x++) {
                Tile tile = floor.getTile(x, y);
                if (tile != null && tile.getActualType().isHazard()) {
                    occupied.add(tile.getPosition());
                }
            }
        }

        int floorNumber = floor.getFloorNumber();

        // On Floor 5+ (boss floor), spawn The Warden boss in the exit section
        if (floorNumber >= 5) {
            Section bossSection = floor.getSectionForPosition(exit).orElse(sections.get(sections.size() - 1));
            Position bossPos = findUnoccupiedFloorTile(floor, bossSection, occupied, start, 6);
            if (bossPos == null) {
                bossPos = findUnoccupiedFloorTile(floor, bossSection, occupied, start, 2);
            }
            if (bossPos != null) {
                occupied.add(bossPos);
                Enemy warden = enemyFactory.createEnemy(EnemyFactory.WARDEN, "warden_f" + floorNumber + "_boss", bossPos);
                generatedEnemies.add(warden);
                if (budgetManager.canAffordEnemy(150)) {
                    budgetManager.spendEnemyBudget(150);
                }
            }
        }

        List<String> allowedEnemies = enemiesForFloor(floorNumber);
        Map<String, Integer> costByType = Map.of(
                EnemyFactory.CRAWLER, 25,
                EnemyFactory.BOMBER, 35,
                EnemyFactory.LEECH, 35,
                EnemyFactory.SENTRY, 40,
                EnemyFactory.SPITTER, 45,
                EnemyFactory.HUNTER, 50,
                EnemyFactory.TANK, 65
        );

        int maxAttempts = 200;
        int attempts = 0;
        int sectionCursor = 0;

        while (budgetManager.canAffordEnemy(25) && attempts < maxAttempts) {
            attempts++;

            List<String> affordable = new ArrayList<>();
            for (String t : allowedEnemies) {
                if (budgetManager.canAffordEnemy(costByType.getOrDefault(t, 25))) {
                    affordable.add(t);
                }
            }

            if (affordable.isEmpty()) {
                break;
            }

            String enemyType = affordable.get(random.nextInt(affordable.size()));
            if (floorNumber == 1 && generatedEnemies.size() < 2 && budgetManager.getRemainingThreatBudget() - costByType.getOrDefault(enemyType, 25) < 25) {
                enemyType = EnemyFactory.CRAWLER;
            }
            int cost = costByType.getOrDefault(enemyType, 25);

            // Spread enemies evenly round-robin across sections
            Section targetSection = sections.get(sectionCursor % sections.size());
            sectionCursor++;

            int minDistanceToStart = (targetSection.getSectionIndex() == 0) ? 4 : 2;
            Position enemyPos = findNonBlockingFloorTile(floor, targetSection, occupied, occupied, start, minDistanceToStart, start, exit);

            if (enemyPos == null) {
                enemyPos = findNonBlockingFloorTile(floor, targetSection, occupied, occupied, start, 1, start, exit);
            }
            if (enemyPos == null) {
                for (Section s : sections) {
                    enemyPos = findNonBlockingFloorTile(floor, s, occupied, occupied, start, 1, start, exit);
                    if (enemyPos != null) {
                        targetSection = s;
                        break;
                    }
                }
            }
            if (enemyPos == null) {
                enemyPos = findAnyUnoccupiedFloorTile(floor, occupied, start);
            }

            if (enemyPos != null) {
                occupied.add(enemyPos);
                String enemyId = enemyType.toLowerCase() + "_f" + floorNumber + "_s" +
                        targetSection.getSectionIndex() + "_" + generatedEnemies.size();
                Enemy enemy = enemyFactory.createEnemy(enemyType, enemyId, enemyPos);
                generatedEnemies.add(enemy);
                budgetManager.spendEnemyBudget(cost);
                attempts = 0;
            }
        }
    }

    private static List<String> hostsForFloor(int floorNumber) {
        return switch (floorNumber) {
            case 1 -> List.of(HostFactory.GUARD, HostFactory.MEDIC);
            case 2 -> List.of(HostFactory.GUARD, HostFactory.MEDIC, HostFactory.BAT, HostFactory.MINER);
            case 3 -> List.of(HostFactory.GUARD, HostFactory.MEDIC, HostFactory.BAT, HostFactory.MINER,
                    HostFactory.DIVER, HostFactory.SCOUT);
            default -> HostFactory.AVAILABLE_TYPES;
        };
    }

    private static List<String> combatHostsForFloor(int floorNumber) {
        return switch (floorNumber) {
            case 1 -> List.of(HostFactory.GUARD);
            case 2 -> List.of(HostFactory.GUARD, HostFactory.MINER);
            case 3 -> List.of(HostFactory.GUARD, HostFactory.MINER, HostFactory.DIVER, HostFactory.SCOUT);
            default -> List.of(HostFactory.GUARD, HostFactory.MINER, HostFactory.DIVER, HostFactory.SCOUT, HostFactory.GHOST);
        };
    }

    private static List<String> enemiesForFloor(int floorNumber) {
        return switch (floorNumber) {
            case 1 -> List.of(EnemyFactory.CRAWLER, EnemyFactory.SENTRY);
            case 2 -> List.of(EnemyFactory.CRAWLER, EnemyFactory.SENTRY, EnemyFactory.BOMBER, EnemyFactory.LEECH);
            case 3 -> List.of(EnemyFactory.CRAWLER, EnemyFactory.SENTRY, EnemyFactory.BOMBER, EnemyFactory.LEECH,
                    EnemyFactory.SPITTER, EnemyFactory.HUNTER);
            default -> List.of(EnemyFactory.CRAWLER, EnemyFactory.SENTRY, EnemyFactory.BOMBER, EnemyFactory.LEECH,
                    EnemyFactory.SPITTER, EnemyFactory.HUNTER, EnemyFactory.TANK);
        };
    }

    private Position findAnyUnoccupiedFloorTile(Floor floor, Set<Position> occupied, Position avoidNear) {
        List<Position> candidates = new ArrayList<>();
        for (int y = 1; y < floor.getHeight() - 1; y++) {
            for (int x = 1; x < floor.getWidth() - 1; x++) {
                Position p = new Position(x, y);
                if (occupied.contains(p)) continue;
                if (avoidNear != null && p.equals(avoidNear)) continue;
                Tile tile = floor.getTile(p);
                if (tile != null && tile.getActualType() == TileType.FLOOR) {
                    candidates.add(p);
                }
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }
        return candidates.get(random.nextInt(candidates.size()));
    }

    private Position findUnoccupiedFloorTile(Floor floor, Section sec, Set<Position> occupied, Position avoidNear, int minDistance) {
        List<Position> candidates = new ArrayList<>();
        int minY = Math.max(1, sec.getStartY());
        int maxY = Math.min(floor.getHeight() - 1, sec.getEndY());
        int minX = Math.max(1, sec.getStartX());
        int maxX = Math.min(floor.getWidth() - 1, sec.getEndX());
        for (int y = minY; y < maxY; y++) {
            for (int x = minX; x < maxX; x++) {
                Position p = new Position(x, y);
                if (occupied.contains(p)) continue;
                Tile tile = floor.getTile(p);
                if (tile != null && tile.getActualType() == TileType.FLOOR) {
                    if (avoidNear != null && p.manhattanDistance(avoidNear) < minDistance) {
                        continue;
                    }
                    candidates.add(p);
                }
            }
        }
        if (candidates.isEmpty()) {
            return null;
        }
        return candidates.get(random.nextInt(candidates.size()));
    }

    public List<Host> getGeneratedHosts() {
        return Collections.unmodifiableList(generatedHosts);
    }

    public List<Enemy> getGeneratedEnemies() {
        return Collections.unmodifiableList(generatedEnemies);
    }

    public List<Hazard> getGeneratedHazards() {
        return Collections.unmodifiableList(generatedHazards);
    }

    public void populateEntities(GameBoard board) {
        if (board == null) return;
        for (Host host : generatedHosts) {
            board.addEntity(host);
        }
        for (Enemy enemy : generatedEnemies) {
            board.addEntity(enemy);
        }
        for (Hazard hazard : generatedHazards) {
            board.addEntity(hazard);
        }
    }
}
