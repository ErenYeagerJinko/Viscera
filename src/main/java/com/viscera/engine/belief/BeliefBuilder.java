package com.viscera.engine.belief;

import com.viscera.engine.generation.SeededRandom;
import com.viscera.engine.model.BatHost;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GuardHost;
import com.viscera.engine.model.Host;
import com.viscera.engine.model.MedicHost;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.ScoutHost;
import com.viscera.engine.model.Section;
import com.viscera.engine.model.Tile;
import com.viscera.engine.model.TileType;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Builds a host's memory of a floor (GDD Appendix D.3 and D.4).
 *
 * <p>Coverage: a host remembers all of its home section, 70 % of the sections next to it and
 * 35 % of the far ones, shifted by its type (Guard -10, Bat 0, Scout +20, Medic -5 points).
 * Tiles it doesn't remember are left out of the map, so they stay dark.</p>
 *
 * <p>Accuracy: each remembered tile is right with probability
 * {@code clamp(0.40, 0.97, base + region - 0.02 x (floor - 1))}, where the region adds +0.10 at
 * home, 0 next door and -0.10 far away. Wrong memories are lies of a plausible kind: a wall
 * remembered as a path, a corridor remembered as a wall, a hazard remembered as floor, at most
 * one mirage exit and one lost exit. Most lies come in small connected patches, so they read as
 * a wrong corridor rather than noise, and only walls that border open ground can lie. Finally the
 * map is checked to still show a way from the start to the exit; if not, the false walls on the
 * real path are put right.</p>
 *
 * <p>The same random seed always gives the same map.</p>
 */
public class BeliefBuilder {

    /** Coverage of the home section, the sections next to it, and the far ones. */
    static final double[] COVERAGE = {1.00, 0.70, 0.35};
    /** Accuracy added at home, next door and far away. */
    static final double[] REGION_ACCURACY = {0.10, 0.0, -0.10};
    /** Accuracy lost on every floor after the first. */
    static final double ACCURACY_PER_FLOOR = 0.02;
    /** Lowest and highest accuracy a tile can have. */
    static final double MIN_ACCURACY = 0.40;
    static final double MAX_ACCURACY = 0.97;
    /** The exit is remembered a little better than other tiles. */
    static final double EXIT_ACCURACY_BONUS = 0.05;
    /** Share of lies placed as patches of 2 to 6 tiles rather than alone. */
    static final double CLUSTER_SHARE = 0.70;
    /** Average tiles per lie seed, so the share of wrong tiles matches the accuracy. */
    private static final double TILES_PER_SEED = CLUSTER_SHARE * 3.0 + (1 - CLUSTER_SHARE);
    /** Of the false memories of a corridor, the share that is a mirage exit (at most one). */
    private static final double MIRAGE_SHARE = 0.05;

    private final SeededRandom random;

    /**
     * Creates a builder.
     *
     * @param random the stream the map is drawn from
     */
    public BeliefBuilder(SeededRandom random) {
        this.random = Objects.requireNonNull(random, "random must not be null");
    }

    /**
     * The random stream in use.
     *
     * @return the stream
     */
    public SeededRandom getRandom() {
        return random;
    }

    /**
     * Builds the host's memory of the floor.
     *
     * @param floor the true floor
     * @param host  the host whose memory it is; its position marks its home section
     * @return the host's belief map
     */
    public BeliefMap constructBeliefMap(Floor floor, Host host) {
        Objects.requireNonNull(floor, "floor must not be null");
        Objects.requireNonNull(host, "host must not be null");
        int floorNumber = Math.max(1, floor.getFloorNumber());
        int home = homeSection(floor, host.getPosition());
        host.setHomeSectionIndex(home);
        double coverageShift = coverageModifier(host);

        BeliefMap map = new BeliefMap();
        Map<Position, Double> accuracy = new HashMap<>();
        // 1. what the host remembers at all, and how well
        for (int y = 0; y < floor.getHeight(); y++) {
            for (int x = 0; x < floor.getWidth(); x++) {
                Tile tile = floor.getTile(x, y);
                // always draw, so one tile's outcome never shifts the next tile's
                double roll = random.nextDouble();
                if (tile == null) {
                    continue;
                }
                Position pos = tile.getPosition();
                int distance = Math.min(2, Math.abs(sectionOf(floor, pos, home) - home));
                boolean border = x == 0 || y == 0 || x == floor.getWidth() - 1 || y == floor.getHeight() - 1;
                boolean anchor = pos.equals(floor.getStartPosition()) || tile.getActualType() == TileType.EXIT_DOOR;
                double coverage = border || anchor ? 1.0 : COVERAGE[distance] + coverageShift;
                if (roll >= coverage) {
                    continue; // no memory of this tile: it stays dark
                }
                map.putBelief(pos, new BeliefTile(pos, tile.getActualType(), false));
                double a = host.getBeliefAccuracy() + REGION_ACCURACY[distance] - ACCURACY_PER_FLOOR * (floorNumber - 1);
                if (tile.getActualType() == TileType.EXIT_DOOR) {
                    a += EXIT_ACCURACY_BONUS;
                }
                accuracy.put(pos, Math.max(MIN_ACCURACY, Math.min(MAX_ACCURACY, a)));
            }
        }

        // 2. lies: only on remembered tiles that could plausibly be misremembered
        List<Position> candidates = new ArrayList<>();
        for (Position pos : accuracy.keySet()) {
            if (canLie(floor, pos)) {
                candidates.add(pos);
            }
        }
        candidates.sort((a, b) -> a.getY() != b.getY() ? Integer.compare(a.getY(), b.getY())
                : Integer.compare(a.getX(), b.getX()));
        for (int i = candidates.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            Position t = candidates.get(i);
            candidates.set(i, candidates.get(j));
            candidates.set(j, t);
        }
        Set<Position> candidateSet = new HashSet<>(candidates);
        boolean[] exitLies = {false, false}; // mirage exit used, lost exit used
        int patches = 0;
        for (Position seed : candidates) {
            double roll = random.nextDouble();
            int size = random.nextDouble() < CLUSTER_SHARE ? 2 + random.nextInt(5) : 1;
            if (map.getBelief(seed).isLie() || roll >= (1 - accuracy.get(seed)) / TILES_PER_SEED) {
                continue;
            }
            TileType trueType = floor.getTile(seed).getActualType();
            patches++;
            for (Position p : patch(floor, seed, size, candidateSet, map)) {
                TileType believed = falseTypeFor(trueType, exitLies);
                if (believed != null) {
                    BeliefTile b = map.getBelief(p);
                    b.setBelievedType(believed);
                    b.setLie(true);
                    b.setPatch(patches); // one false memory, caught once
                }
            }
        }

        // 3. never make every way look blocked
        keepAWayOpen(floor, map);
        return map;
    }

    /**
     * A plausible false memory for a tile type (GDD D.4), ignoring the one-per-map limits.
     *
     * @param trueType the tile's real type
     * @return the type the host wrongly remembers
     */
    public TileType generateDeceptiveTileType(TileType trueType) {
        TileType t = falseTypeFor(trueType, new boolean[]{false, false});
        return t == null ? TileType.WALL : t;
    }

    private TileType falseTypeFor(TileType trueType, boolean[] exitLies) {
        if (trueType == null) {
            return null;
        }
        if (trueType.isHazard()) {
            return TileType.FLOOR; // masked hazard
        }
        return switch (trueType) {
            case WALL -> TileType.FLOOR; // phantom path
            case FLOOR -> {
                if (!exitLies[0] && random.nextDouble() < MIRAGE_SHARE) {
                    exitLies[0] = true;
                    yield TileType.EXIT_DOOR; // mirage exit
                }
                yield TileType.WALL; // false wall
            }
            case EXIT_DOOR -> {
                if (exitLies[1]) {
                    yield null;
                }
                exitLies[1] = true;
                yield TileType.FLOOR; // lost exit
            }
            default -> null;
        };
    }

    /** A connected patch of up to {@code size} tiles of the seed's type that can still lie. */
    private static List<Position> patch(Floor floor, Position seed, int size, Set<Position> candidates, BeliefMap map) {
        TileType type = floor.getTile(seed).getActualType();
        List<Position> out = new ArrayList<>();
        ArrayDeque<Position> queue = new ArrayDeque<>(List.of(seed));
        Set<Position> seen = new HashSet<>(List.of(seed));
        while (!queue.isEmpty() && out.size() < size) {
            Position p = queue.poll();
            out.add(p);
            for (Position n : neighbours(p)) {
                if (seen.add(n) && candidates.contains(n) && !map.getBelief(n).isLie()
                        && floor.getTile(n).getActualType() == type) {
                    queue.add(n);
                }
            }
        }
        return out;
    }

    /**
     * Whether a tile may be misremembered: not on the edge, not the start, and for a wall only
     * one that borders open ground (a wall deep inside rock would be noise, not a believable path).
     */
    static boolean canLie(Floor floor, Position pos) {
        int x = pos.getX();
        int y = pos.getY();
        if (x <= 0 || y <= 0 || x >= floor.getWidth() - 1 || y >= floor.getHeight() - 1
                || pos.equals(floor.getStartPosition())) {
            return false;
        }
        Tile tile = floor.getTile(pos);
        if (tile == null) {
            return false;
        }
        if (tile.getActualType() != TileType.WALL) {
            return true;
        }
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                Tile n = floor.getTile(x + dx, y + dy);
                if (n != null && n.getActualType().isPassable()) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * If the host's memory shows no way from the start to the exit, puts right the false walls
     * on the real shortest path, so the map never makes the floor look impossible.
     */
    static void keepAWayOpen(Floor floor, BeliefMap map) {
        Position start = floor.getStartPosition();
        Position exit = floor.getExitPosition();
        if (start == null || exit == null || believedPath(floor, map, start, exit)) {
            return;
        }
        for (Position p : truePath(floor, start, exit)) {
            BeliefTile b = map.getBelief(p);
            if (b != null && b.isLie() && !b.getBelievedType().isPassable()) {
                b.setBelievedType(floor.getTile(p).getActualType());
                b.setLie(false);
            }
        }
    }

    /** Whether the believed map has a way from start to exit; tiles with no memory count as open. */
    static boolean believedPath(Floor floor, BeliefMap map, Position start, Position exit) {
        return !search(floor, start, exit, p -> {
            BeliefTile b = map.getBelief(p);
            return b == null || b.getBelievedType().isPassable();
        }).isEmpty();
    }

    private static List<Position> truePath(Floor floor, Position start, Position exit) {
        return search(floor, start, exit, p -> floor.getTile(p).getActualType().isPassable());
    }

    /** Shortest path by breadth-first search, or an empty list. */
    private static List<Position> search(Floor floor, Position start, Position goal,
                                         java.util.function.Predicate<Position> open) {
        Map<Position, Position> from = new HashMap<>();
        ArrayDeque<Position> queue = new ArrayDeque<>(List.of(start));
        from.put(start, start);
        while (!queue.isEmpty()) {
            Position p = queue.poll();
            if (p.equals(goal)) {
                List<Position> path = new ArrayList<>();
                for (Position c = p; !c.equals(start); c = from.get(c)) {
                    path.add(c);
                }
                return path;
            }
            for (Position n : neighbours(p)) {
                if (floor.inBounds(n) && !from.containsKey(n) && floor.getTile(n) != null
                        && (n.equals(goal) || open.test(n))) {
                    from.put(n, p);
                    queue.add(n);
                }
            }
        }
        return List.of();
    }

    private static List<Position> neighbours(Position p) {
        return List.of(new Position(p.getX() + 1, p.getY()), new Position(p.getX() - 1, p.getY()),
                new Position(p.getX(), p.getY() + 1), new Position(p.getX(), p.getY() - 1));
    }

    /**
     * The section a host calls home: the one it stands in when its memory is built.
     *
     * @param floor the floor
     * @param pos   where the host stands
     * @return the section index, 0 when the position is in no section
     */
    static int homeSection(Floor floor, Position pos) {
        return pos == null ? 0 : floor.getSectionForPosition(pos).map(Section::getSectionIndex).orElse(0);
    }

    private static int sectionOf(Floor floor, Position pos, int fallback) {
        return floor.getSectionForPosition(pos).map(Section::getSectionIndex).orElse(fallback);
    }

    /**
     * How much more or less of the floor a host type remembers (GDD D.3), as a fraction.
     *
     * @param host the host
     * @return the coverage shift, for example -0.10 for a Guard
     */
    static double coverageModifier(Host host) {
        if (host instanceof ScoutHost) {
            return 0.20;
        } else if (host instanceof GuardHost) {
            return -0.10;
        } else if (host instanceof MedicHost) {
            return -0.05;
        } else if (host instanceof BatHost) {
            return 0.0;
        }
        return 0.0;
    }
}
