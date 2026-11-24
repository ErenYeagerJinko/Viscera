package com.viscera.engine.belief;

import com.viscera.engine.generation.SeededRandom;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.Host;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.Section;
import com.viscera.engine.model.Tile;
import com.viscera.engine.model.TileType;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Constructs an imperfect subjective BeliefMap for a host possessing a specific belief accuracy.
 * Procedurally introduces plausible cognitive distortions and lies:
 * - Dangerous traps (spikes, poison vents) masked as ordinary walkable floors.
 * - Impassable solid walls perceived as phantom hallways.
 * - Safe floor corridors perceived as phantom walls or traps.
 * Objective anchors (e.g. exit doors) remain uncorrupted.
 */
public class BeliefBuilder {

    private final SeededRandom random;

    public BeliefBuilder(SeededRandom random) {
        this.random = Objects.requireNonNull(random, "random must not be null");
    }

    public SeededRandom getRandom() {
        return random;
    }

    /**
     * Constructs a complete BeliefMap for the given floor based on the host's belief accuracy.
     * Enforces a bounded lie budget of 3 to 6 lies per section to eliminate perceptual static noise.
     *
     * @param floor the ground-truth physical floor
     * @param host  the possessing host with cognitive accuracy stats
     * @return populated, imperfect BeliefMap
     */
    public BeliefMap constructBeliefMap(Floor floor, Host host) {
        Objects.requireNonNull(floor, "floor must not be null");
        Objects.requireNonNull(host, "host must not be null");

        BeliefMap map = new BeliefMap();
        float accuracy = host.getBeliefAccuracy();

        // 1. Initialize all floor tiles with ground truth
        for (int y = 0; y < floor.getHeight(); y++) {
            for (int x = 0; x < floor.getWidth(); x++) {
                Tile actualTile = floor.getTile(x, y);
                if (actualTile == null) {
                    continue;
                }
                Position pos = actualTile.getPosition();
                map.putBelief(pos, new BeliefTile(pos, actualTile.getActualType(), false));
            }
        }

        // 2. Bound lies per section (3 to 6 lies per section)
        List<Section> sections = floor.getSections();
        if (sections != null && !sections.isEmpty()) {
            for (Section sec : sections) {
                int baseLies = 3 + Math.round((1.0f - accuracy) * 7.5f);
                int lieBudget = Math.min(6, Math.max(3, baseLies));

                List<Tile> candidates = new ArrayList<>();
                for (int y = sec.getStartY() + 1; y < sec.getEndY() - 1; y++) {
                    for (int x = sec.getStartX() + 1; x < sec.getEndX() - 1; x++) {
                        Tile tile = floor.getTile(x, y);
                        if (tile == null) continue;
                        Position p = tile.getPosition();

                        if (x == 0 || y == 0 || x == floor.getWidth() - 1 || y == floor.getHeight() - 1) {
                            continue;
                        }
                        if (p.equals(floor.getStartPosition()) || p.equals(floor.getExitPosition())) {
                            continue;
                        }
                        if (tile.getActualType() == TileType.EXIT_DOOR) {
                            continue;
                        }

                        candidates.add(tile);
                    }
                }

                int liesToApply = Math.min(lieBudget, candidates.size());
                for (int i = 0; i < liesToApply; i++) {
                    int swapIdx = i + random.nextInt(candidates.size() - i);
                    Tile chosen = candidates.get(swapIdx);
                    candidates.set(swapIdx, candidates.get(i));
                    candidates.set(i, chosen);

                    Position pos = chosen.getPosition();
                    TileType deceptiveType = generateDeceptiveTileType(chosen.getActualType());
                    map.putBelief(pos, new BeliefTile(pos, deceptiveType, true));
                }
            }
        } else {
            // Fallback for unpartitioned test floors: 3 to 6 lies total
            int baseLies = 3 + Math.round((1.0f - accuracy) * 7.5f);
            int lieBudget = Math.min(6, Math.max(3, baseLies));
            List<Tile> candidates = new ArrayList<>();
            for (int y = 1; y < floor.getHeight() - 1; y++) {
                for (int x = 1; x < floor.getWidth() - 1; x++) {
                    Tile tile = floor.getTile(x, y);
                    if (tile == null) continue;
                    Position p = tile.getPosition();
                    if (p.equals(floor.getStartPosition()) || p.equals(floor.getExitPosition())) continue;
                    if (tile.getActualType() == TileType.EXIT_DOOR) continue;
                    candidates.add(tile);
                }
            }
            int liesToApply = Math.min(lieBudget, candidates.size());
            for (int i = 0; i < liesToApply; i++) {
                int swapIdx = i + random.nextInt(candidates.size() - i);
                Tile chosen = candidates.get(swapIdx);
                candidates.set(swapIdx, candidates.get(i));
                candidates.set(i, chosen);

                Position pos = chosen.getPosition();
                TileType deceptiveType = generateDeceptiveTileType(chosen.getActualType());
                map.putBelief(pos, new BeliefTile(pos, deceptiveType, true));
            }
        }

        return map;
    }

    /**
     * Generates a plausible false tile type that diverges from ground truth.
     *
     * @param actualType the real tile type
     * @return a plausible deceptive tile type
     */
    public TileType generateDeceptiveTileType(TileType actualType) {
        return switch (actualType) {
            case SPIKES, POISON_VENT, DEEP_WATER -> TileType.FLOOR; // Lethal deception: trap appears safe
            case WALL -> TileType.FLOOR;                           // Phantom hallway: impassable wall appears open
            case FLOOR -> (random.nextBoolean()) ? TileType.WALL : TileType.SPIKES; // Phantom blockage or paranoia trap
            default -> (actualType == TileType.EMPTY) ? TileType.FLOOR : TileType.WALL;
        };
    }
}
