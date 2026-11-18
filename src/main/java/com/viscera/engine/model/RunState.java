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
        this.recallsRemaining = DEFAULT_RECALLS_PER_FLOOR;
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
        this.recallsRemaining = DEFAULT_RECALLS_PER_FLOOR;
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
