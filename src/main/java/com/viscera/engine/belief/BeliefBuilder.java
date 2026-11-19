package com.viscera.engine.belief;

import com.viscera.engine.generation.SeededRandom;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.Host;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.Tile;
import com.viscera.engine.model.TileType;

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

        for (int y = 0; y < floor.getHeight(); y++) {
            for (int x = 0; x < floor.getWidth(); x++) {
                Tile actualTile = floor.getTile(x, y);
                if (actualTile == null) {
                    continue;
                }

                Position pos = actualTile.getPosition();
                TileType actualType = actualTile.getActualType();

                // Exit doors and boundary exterior are never lied about
                if (actualType == TileType.EXIT_DOOR || x == 0 || y == 0 ||
                        x == floor.getWidth() - 1 || y == floor.getHeight() - 1) {
                    map.putBelief(pos, new BeliefTile(pos, actualType, false));
                    continue;
                }

                boolean rollSuccess = random.nextFloat() < accuracy;
                if (rollSuccess) {
                    map.putBelief(pos, new BeliefTile(pos, actualType, false));
                } else {
                    TileType deceptiveType = generateDeceptiveTileType(actualType);
                    map.putBelief(pos, new BeliefTile(pos, deceptiveType, true));
                }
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
