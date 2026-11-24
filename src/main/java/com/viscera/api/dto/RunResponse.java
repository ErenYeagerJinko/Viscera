package com.viscera.api.dto;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Authoritative response payload conveyed to clients reflecting updated game world state,
 * subjective belief map, visible entities, and outcome flags per GDD §8.6 and plan.md §3.1.3.
 */
public class RunResponse implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private String runId;
    private int floorNumber = 1;
    private int sectionIndex = 0;
    private float previewTimeLeft = 0.0f;
    private int trustScore = 100;
    private int turnCount = 0;

    private FloorDto floor;
    private List<EntityDto> visibleEntities;
    private List<String> eventLog;

    private boolean isFloorComplete = false;
    private boolean isGameOver = false;
    private int parTurns = 0;            // 0 when unknown
    private int recallsRemaining = -1;   // -1 when unknown
    private int liesCaught = 0;          // lies caught on this floor
    private String possessedHostId;
    private long seed;                   // the run's seed, for the summary and relic offers      // entity id of the host the parasite is in; null while hostless

    public RunResponse() {
        this.visibleEntities = new ArrayList<>();
        this.eventLog = new ArrayList<>();
    }

    public RunResponse(String runId, int floorNumber, int sectionIndex, float previewTimeLeft,
                       int trustScore, int turnCount, FloorDto floor,
                       List<EntityDto> visibleEntities, List<String> eventLog,
                       boolean isFloorComplete, boolean isGameOver) {
        this.runId = runId;
        this.floorNumber = floorNumber;
        this.sectionIndex = sectionIndex;
        this.previewTimeLeft = previewTimeLeft;
        this.trustScore = trustScore;
        this.turnCount = turnCount;
        this.floor = floor;
        this.visibleEntities = (visibleEntities != null) ? new ArrayList<>(visibleEntities) : new ArrayList<>();
        this.eventLog = (eventLog != null) ? new ArrayList<>(eventLog) : new ArrayList<>();
        this.isFloorComplete = isFloorComplete;
        this.isGameOver = isGameOver;
    }

    public String getRunId() {
        return runId;
    }

    public void setRunId(String runId) {
        this.runId = runId;
    }

    public int getFloorNumber() {
        return floorNumber;
    }

    public void setFloorNumber(int floorNumber) {
        this.floorNumber = floorNumber;
    }

    public int getSectionIndex() {
        return sectionIndex;
    }

    public void setSectionIndex(int sectionIndex) {
        this.sectionIndex = sectionIndex;
    }

    public float getPreviewTimeLeft() {
        return previewTimeLeft;
    }

    public void setPreviewTimeLeft(float previewTimeLeft) {
        this.previewTimeLeft = previewTimeLeft;
    }

    public int getTrustScore() {
        return trustScore;
    }

    public void setTrustScore(int trustScore) {
        this.trustScore = trustScore;
    }

    public int getTurnCount() {
        return turnCount;
    }

    public void setTurnCount(int turnCount) {
        this.turnCount = turnCount;
    }

    public FloorDto getFloor() {
        return floor;
    }

    public void setFloor(FloorDto floor) {
        this.floor = floor;
    }

    public List<EntityDto> getVisibleEntities() {
        return visibleEntities;
    }

    public void setVisibleEntities(List<EntityDto> visibleEntities) {
        this.visibleEntities = (visibleEntities != null) ? new ArrayList<>(visibleEntities) : new ArrayList<>();
    }

    public List<String> getEventLog() {
        return eventLog;
    }

    public void setEventLog(List<String> eventLog) {
        this.eventLog = (eventLog != null) ? new ArrayList<>(eventLog) : new ArrayList<>();
    }

    public boolean isFloorComplete() {
        return isFloorComplete;
    }

    public void setFloorComplete(boolean floorComplete) {
        isFloorComplete = floorComplete;
    }

    public boolean isGameOver() {
        return isGameOver;
    }

    public void setGameOver(boolean gameOver) {
        isGameOver = gameOver;
    }

    /**
     * Par for the current floor (GDD: shortest path x 1.4, rounded up).
     *
     * @return par in turns, or 0 when unknown
     */
    public int getParTurns() {
        return parTurns;
    }

    /**
     * Sets the par for the current floor.
     *
     * @param parTurns par in turns
     */
    public void setParTurns(int parTurns) {
        this.parTurns = parTurns;
    }

    /**
     * Recalls left on this floor (GDD: 2 per floor).
     *
     * @return recalls left, or -1 when unknown
     */
    public int getRecallsRemaining() {
        return recallsRemaining;
    }

    /**
     * Sets the recalls left on this floor.
     *
     * @param recallsRemaining recalls left
     */
    public void setRecallsRemaining(int recallsRemaining) {
        this.recallsRemaining = recallsRemaining;
    }

    /**
     * Lies caught on the current floor.
     *
     * @return the number of lies
     */
    public int getLiesCaught() {
        return liesCaught;
    }

    /**
     * Sets the lies caught on the current floor.
     *
     * @param liesCaught the number of lies
     */
    public void setLiesCaught(int liesCaught) {
        this.liesCaught = liesCaught;
    }

    /**
     * The entity id of the host the parasite is in.
     *
     * @return the host's id, or {@code null} while the parasite is hostless
     */
    public String getPossessedHostId() {
        return possessedHostId;
    }

    /**
     * Sets the entity id of the host the parasite is in.
     *
     * @param possessedHostId the host's id, or {@code null} while hostless
     */
    public void setPossessedHostId(String possessedHostId) {
        this.possessedHostId = possessedHostId;
    }

    /**
     * The seed the run was generated from (the server picks one when the client sends 0).
     *
     * @return the seed
     */
    public long getSeed() {
        return seed;
    }

    /**
     * Sets the seed the run was generated from.
     *
     * @param seed the seed
     */
    public void setSeed(long seed) {
        this.seed = seed;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        RunResponse that = (RunResponse) o;
        return floorNumber == that.floorNumber &&
                sectionIndex == that.sectionIndex &&
                Float.compare(that.previewTimeLeft, previewTimeLeft) == 0 &&
                trustScore == that.trustScore &&
                turnCount == that.turnCount &&
                isFloorComplete == that.isFloorComplete &&
                isGameOver == that.isGameOver &&
                Objects.equals(runId, that.runId) &&
                Objects.equals(floor, that.floor) &&
                Objects.equals(visibleEntities, that.visibleEntities) &&
                Objects.equals(eventLog, that.eventLog);
    }

    @Override
    public int hashCode() {
        return Objects.hash(runId, floorNumber, sectionIndex, previewTimeLeft, trustScore,
                turnCount, floor, visibleEntities, eventLog, isFloorComplete, isGameOver);
    }

    @Override
    public String toString() {
        return "RunResponse{" +
                "runId='" + runId + '\'' +
                ", floorNumber=" + floorNumber +
                ", sectionIndex=" + sectionIndex +
                ", trustScore=" + trustScore +
                ", turnCount=" + turnCount +
                ", isFloorComplete=" + isFloorComplete +
                ", isGameOver=" + isGameOver +
                '}';
    }
}
