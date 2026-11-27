package com.viscera.engine.belief;

import com.viscera.engine.model.Position;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Spatial representation of the host's imperfect internal cognitive map.
 * Maps coordinates to BeliefTile instances, tracking subjective perceptions,
 * deceptive lies, and player-verified terrain tiles.
 */
public class BeliefMap implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final Map<Position, BeliefTile> beliefTiles;
    /** False memories already exposed; their other tiles are put right without counting again. */
    private java.util.HashSet<Integer> exposedPatches = new java.util.HashSet<>();

    public BeliefMap() {
        this.beliefTiles = new HashMap<>();
    }

    public BeliefMap(Map<Position, BeliefTile> initialBeliefs) {
        this.beliefTiles = new HashMap<>();
        if (initialBeliefs != null) {
            this.beliefTiles.putAll(initialBeliefs);
        }
    }

    public BeliefTile getBelief(Position pos) {
        if (pos == null) {
            return null;
        }
        return beliefTiles.get(pos);
    }

    public void putBelief(Position pos, BeliefTile tile) {
        if (pos != null && tile != null) {
            beliefTiles.put(pos, tile);
        }
    }

    public boolean contains(Position pos) {
        return pos != null && beliefTiles.containsKey(pos);
    }

    public boolean isTileVerified(Position pos) {
        BeliefTile tile = getBelief(pos);
        return tile != null && tile.isVerified();
    }

    public Collection<BeliefTile> getAllBeliefs() {
        return Collections.unmodifiableCollection(beliefTiles.values());
    }

    public Map<Position, BeliefTile> getBeliefTiles() {
        return Collections.unmodifiableMap(beliefTiles);
    }

    public int getLieCount() {
        int count = 0;
        for (BeliefTile tile : beliefTiles.values()) {
            if (tile.isLie()) {
                count++;
            }
        }
        return count;
    }

    public int getVerifiedCount() {
        int count = 0;
        for (BeliefTile tile : beliefTiles.values()) {
            if (tile.isVerified()) {
                count++;
            }
        }
        return count;
    }

    public int size() {
        return beliefTiles.size();
    }

    /**
     * Marks a false memory as exposed. One false memory is one lie, however many tiles it covers.
     *
     * @param patch the patch number
     * @return true the first time, false if it was already exposed
     */
    public boolean exposePatch(int patch) {
        if (exposedPatches == null) {
            exposedPatches = new java.util.HashSet<>();
        }
        return patch <= 0 || exposedPatches.add(patch);
    }
}
