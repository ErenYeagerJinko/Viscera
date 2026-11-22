package com.viscera.snapshot;

import com.viscera.engine.belief.BeliefMap;
import com.viscera.engine.generation.SeededRandom;
import com.viscera.engine.model.Enemy;
import com.viscera.engine.model.Host;
import com.viscera.engine.model.Parasite;
import com.viscera.engine.model.Relic;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Serialized binary snapshot representing an active roguelike game run per GDD §8.6 and plan.md §2.3.1.
 *
 * <p>Captures full runtime state: generator seed, floor progress, metrics, player parasite,
 * active host possession, subjective cognitive belief map, enemies, relics, and PRNG state.</p>
 */
public class RunSnapshot implements Serializable {

    @Serial
    private static final long serialVersionUID = 1001L;

    private int generatorVersion = 1;
    private long seed;
    private int floorIndex;
    private int sectionIndex;
    private int turnCount;
    private int trustScore;

    private Parasite parasiteState;
    private Host activeHostState;
    private BeliefMap beliefMap;
    private List<Enemy> enemyStates;
    private List<Relic> relics;
    private SeededRandom randomState;

    /**
     * Default constructor for serialization protocols.
     */
    public RunSnapshot() {
        this.enemyStates = new ArrayList<>();
        this.relics = new ArrayList<>();
    }

    /**
     * Constructs a complete RunSnapshot with all game metrics and entities.
     *
     * @param generatorVersion world generator schema version
     * @param seed             initial 64-bit procedural generation seed
     * @param floorIndex       current dungeon floor number
     * @param sectionIndex     current section index within floor
     * @param turnCount        total elapsed turns
     * @param trustScore       active host trust/cognitive score
     * @param parasiteState    serialized player parasite state
     * @param activeHostState  serialized active host entity (nullable if hostless)
     * @param beliefMap        subjective belief map
     * @param enemyStates      list of alive enemies on the floor
     * @param relics           list of collected relics
     * @param randomState      internal PRNG seed state
     */
    public RunSnapshot(int generatorVersion, long seed, int floorIndex, int sectionIndex,
                       int turnCount, int trustScore, Parasite parasiteState,
                       Host activeHostState, BeliefMap beliefMap,
                       List<Enemy> enemyStates, List<Relic> relics,
                       SeededRandom randomState) {
        this.generatorVersion = generatorVersion;
        this.seed = seed;
        this.floorIndex = floorIndex;
        this.sectionIndex = sectionIndex;
        this.turnCount = turnCount;
        this.trustScore = trustScore;
        this.parasiteState = parasiteState;
        this.activeHostState = activeHostState;
        this.beliefMap = beliefMap;
        this.enemyStates = (enemyStates != null) ? new ArrayList<>(enemyStates) : new ArrayList<>();
        this.relics = (relics != null) ? new ArrayList<>(relics) : new ArrayList<>();
        this.randomState = randomState;
    }

    public int getGeneratorVersion() {
        return generatorVersion;
    }

    public void setGeneratorVersion(int generatorVersion) {
        this.generatorVersion = generatorVersion;
    }

    public long getSeed() {
        return seed;
    }

    public void setSeed(long seed) {
        this.seed = seed;
    }

    public int getFloorIndex() {
        return floorIndex;
    }

    public void setFloorIndex(int floorIndex) {
        this.floorIndex = floorIndex;
    }

    public int getSectionIndex() {
        return sectionIndex;
    }

    public void setSectionIndex(int sectionIndex) {
        this.sectionIndex = sectionIndex;
    }

    public int getTurnCount() {
        return turnCount;
    }

    public void setTurnCount(int turnCount) {
        this.turnCount = turnCount;
    }

    public int getTrustScore() {
        return trustScore;
    }

    public void setTrustScore(int trustScore) {
        this.trustScore = trustScore;
    }

    public Parasite getParasiteState() {
        return parasiteState;
    }

    public void setParasiteState(Parasite parasiteState) {
        this.parasiteState = parasiteState;
    }

    public Host getActiveHostState() {
        return activeHostState;
    }

    public void setActiveHostState(Host activeHostState) {
        this.activeHostState = activeHostState;
    }

    public BeliefMap getBeliefMap() {
        return beliefMap;
    }

    public void setBeliefMap(BeliefMap beliefMap) {
        this.beliefMap = beliefMap;
    }

    public List<Enemy> getEnemyStates() {
        return enemyStates;
    }

    public void setEnemyStates(List<Enemy> enemyStates) {
        this.enemyStates = (enemyStates != null) ? new ArrayList<>(enemyStates) : new ArrayList<>();
    }

    public List<Relic> getRelics() {
        return relics;
    }

    public void setRelics(List<Relic> relics) {
        this.relics = (relics != null) ? new ArrayList<>(relics) : new ArrayList<>();
    }

    public SeededRandom getRandomState() {
        return randomState;
    }

    public void setRandomState(SeededRandom randomState) {
        this.randomState = randomState;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        RunSnapshot that = (RunSnapshot) o;
        return generatorVersion == that.generatorVersion &&
                seed == that.seed &&
                floorIndex == that.floorIndex &&
                sectionIndex == that.sectionIndex &&
                turnCount == that.turnCount &&
                trustScore == that.trustScore &&
                Objects.equals(parasiteState, that.parasiteState) &&
                Objects.equals(activeHostState, that.activeHostState) &&
                Objects.equals(beliefMap, that.beliefMap) &&
                Objects.equals(enemyStates, that.enemyStates) &&
                Objects.equals(relics, that.relics);
    }

    @Override
    public int hashCode() {
        return Objects.hash(generatorVersion, seed, floorIndex, sectionIndex, turnCount, trustScore,
                parasiteState, activeHostState, beliefMap, enemyStates, relics);
    }

    @Override
    public String toString() {
        return "RunSnapshot{" +
                "generatorVersion=" + generatorVersion +
                ", seed=" + seed +
                ", floorIndex=" + floorIndex +
                ", sectionIndex=" + sectionIndex +
                ", turnCount=" + turnCount +
                ", trustScore=" + trustScore +
                ", parasiteState=" + parasiteState +
                ", activeHostState=" + activeHostState +
                ", enemyStatesCount=" + (enemyStates != null ? enemyStates.size() : 0) +
                ", relicsCount=" + (relics != null ? relics.size() : 0) +
                '}';
    }
}
