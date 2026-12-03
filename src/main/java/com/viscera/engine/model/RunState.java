package com.viscera.engine.model;

import java.io.Serial;
import java.io.Serializable;

public class RunState implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private static final int MAX_TRUST = 100;
    private static final int MIN_TRUST = 0;
    private static final int DEFAULT_RECALLS_PER_FLOOR = 2;

    private final long seed;
    private int currentFloorIndex;
    private int currentSectionIndex;
    private int turnCount;
    private int floorTurnCount;
    private int trustScore;
    private int totalLiesCaught;
    private int floorLiesCaught;
    private int recallsRemaining;
    private int totalScore;
    private boolean active;
    private boolean victory;
    private boolean gameOver;
    /** Relics taken so far this run, in order (GDD 4.4). */
    private java.util.ArrayList<RelicType> relics = new java.util.ArrayList<>();

    public RunState(long seed) {
        this.seed = seed;
        this.currentFloorIndex = 1;
        this.currentSectionIndex = 0;
        this.turnCount = 0;
        this.floorTurnCount = 0;
        this.trustScore = MAX_TRUST;
        this.totalLiesCaught = 0;
        this.floorLiesCaught = 0;
        this.recallsRemaining = DEFAULT_RECALLS_PER_FLOOR;
        this.totalScore = 0;
        this.active = true;
        this.victory = false;
        this.gameOver = false;
    }

    public long getSeed() {
        return seed;
    }

    public int getCurrentFloorIndex() {
        return currentFloorIndex;
    }

    public void setCurrentFloorIndex(int currentFloorIndex) {
        this.currentFloorIndex = currentFloorIndex;
    }

    public void nextFloor() {
        this.currentFloorIndex++;
        this.currentSectionIndex = 0;
        this.floorTurnCount = 0;
        this.floorLiesCaught = 0;
        this.trustScore = MAX_TRUST;
        resetRecalls();
    }

    public int getCurrentSectionIndex() {
        return currentSectionIndex;
    }

    public void setCurrentSectionIndex(int currentSectionIndex) {
        this.currentSectionIndex = currentSectionIndex;
    }

    public int getTurnCount() {
        return turnCount;
    }

    public int getFloorTurnCount() {
        return floorTurnCount;
    }

    public void incrementTurn() {
        this.turnCount++;
        this.floorTurnCount++;
    }

    public int getTrustScore() {
        return trustScore;
    }

    public void setTrustScore(int trustScore) {
        this.trustScore = Math.clamp(trustScore, MIN_TRUST, MAX_TRUST);
    }

    public void adjustTrust(int delta) {
        setTrustScore(this.trustScore + delta);
    }

    public int getTotalLiesCaught() {
        return totalLiesCaught;
    }

    public int getFloorLiesCaught() {
        return floorLiesCaught;
    }

    public void incrementLiesCaught() {
        this.totalLiesCaught++;
        this.floorLiesCaught++;
    }

    public int getRecallsRemaining() {
        return recallsRemaining;
    }

    public boolean useRecall() {
        if (recallsRemaining > 0) {
            recallsRemaining--;
            return true;
        }
        return false;
    }

    public void resetRecalls() {
        // Chrono Anchor: one extra recall per floor (GDD 4.4)
        this.recallsRemaining = DEFAULT_RECALLS_PER_FLOOR + (hasRelic(RelicType.CHRONO_ANCHOR) ? 1 : 0);
    }

    /**
     * Takes a relic for the rest of the run. Chrono Anchor's extra recall applies to the
     * floor about to start as well.
     *
     * @param relic the relic chosen after a floor
     */
    public void addRelic(RelicType relic) {
        if (relic == null || hasRelic(relic)) {
            return;
        }
        relics().add(relic);
        if (relic == RelicType.CHRONO_ANCHOR) {
            recallsRemaining++;
        }
    }

    /**
     * Whether the run holds a relic.
     *
     * @param relic the relic
     * @return true if it was taken
     */
    public boolean hasRelic(RelicType relic) {
        return relics().contains(relic);
    }

    /**
     * The relics taken so far.
     *
     * @return the relics, in the order they were taken
     */
    public java.util.List<RelicType> getRelics() {
        return java.util.List.copyOf(relics());
    }

    /** The relic list, also for runs saved before relics were stored. */
    private java.util.ArrayList<RelicType> relics() {
        if (relics == null) {
            relics = new java.util.ArrayList<>();
        }
        return relics;
    }

    public int getTotalScore() {
        return totalScore;
    }

    public void addScore(int points) {
        this.totalScore += Math.max(0, points);
    }

    public boolean isActive() {
        return active && !gameOver && !victory;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isVictory() {
        return victory;
    }

    public void setVictory(boolean victory) {
        this.victory = victory;
        if (victory) {
            this.active = false;
        }
    }

    public boolean isGameOver() {
        return gameOver;
    }

    public void setGameOver(boolean gameOver) {
        this.gameOver = gameOver;
        if (gameOver) {
            this.active = false;
        }
    }
}
