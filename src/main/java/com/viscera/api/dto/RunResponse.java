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

    /** The run's id. */
    private String runId;
    /** The floor number, starting at 1. */
    private int floorNumber = 1;
    /** The current section, 0 to 3. */
    private int sectionIndex = 0;
    /** Seconds the true map is shown for; 0 for the normal belief view. */
    private float previewTimeLeft = 0.0f;
    /** The host's trust, 0 to 100. */
    private int trustScore = 100;
    /** Turns taken in this run. */
    private int turnCount = 0;

    /** The floor as the host believes it. */
    private FloorDto floor;
    /** The characters the parasite can see. */
    private List<EntityDto> visibleEntities;
    /** The run's message log. */
    private List<String> eventLog;

    /** Whether the floor has just been completed. */
    private boolean isFloorComplete = false;
    /** Whether the run has ended. */
    private boolean isGameOver = false;
    /** Par for this floor, 0 when unknown. */
    private int parTurns = 0;            // 0 when unknown
    /** Recalls left on this floor, -1 when unknown. */
    private int recallsRemaining = -1;   // -1 when unknown
    /** Lies caught on this floor. */
    private int liesCaught = 0;          // lies caught on this floor
    /** The id of the host the parasite is in, or null while hostless. */
    private String possessedHostId;
    /** Turns remaining before the possessed host's ability is ready again. */
    private int abilityCooldown;
    /** The run's seed. */
    private long seed;                   // the run's seed, for the summary and relic offers      // entity id of the host the parasite is in; null while hostless

    /**
     * Creates an empty RunResponse, for JSON.
     */
    public RunResponse() {
        this.visibleEntities = new ArrayList<>();
        this.eventLog = new ArrayList<>();
    }

    /**
     * Creates a RunResponse.
     *
     * @param runId the run's id
     * @param floorNumber the floor number, starting at 1
     * @param sectionIndex the current section, 0 to 3
     * @param previewTimeLeft seconds the true map is shown for; 0 for the normal belief view
     * @param trustScore the host's trust, 0 to 100
     * @param turnCount turns taken in this run
     * @param floor the floor as the host believes it
     * @param visibleEntities the characters the parasite can see
     * @param eventLog the run's message log
     * @param isFloorComplete whether the floor has just been completed
     * @param isGameOver whether the run has ended
     */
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

    /**
     * The run's id.
     *
     * @return the run's id
     */
    public String getRunId() {
        return runId;
    }

    /**
     * Sets the run's id.
     *
     * @param runId the run's id
     */
    public void setRunId(String runId) {
        this.runId = runId;
    }

    /**
     * The floor number, starting at 1.
     *
     * @return the floor number, starting at 1
     */
    public int getFloorNumber() {
        return floorNumber;
    }

    /**
     * Sets the floor number, starting at 1.
     *
     * @param floorNumber the floor number, starting at 1
     */
    public void setFloorNumber(int floorNumber) {
        this.floorNumber = floorNumber;
    }

    /**
     * The current section, 0 to 3.
     *
     * @return the current section, 0 to 3
     */
    public int getSectionIndex() {
        return sectionIndex;
    }

    /**
     * Sets the current section, 0 to 3.
     *
     * @param sectionIndex the current section, 0 to 3
     */
    public void setSectionIndex(int sectionIndex) {
        this.sectionIndex = sectionIndex;
    }

    /**
     * Seconds the true map is shown for; 0 for the normal belief view.
     *
     * @return seconds the true map is shown for; 0 for the normal belief view
     */
    public float getPreviewTimeLeft() {
        return previewTimeLeft;
    }

    /**
     * Sets seconds the true map is shown for; 0 for the normal belief view.
     *
     * @param previewTimeLeft seconds the true map is shown for; 0 for the normal belief view
     */
    public void setPreviewTimeLeft(float previewTimeLeft) {
        this.previewTimeLeft = previewTimeLeft;
    }

    /**
     * The host's trust, 0 to 100.
     *
     * @return the host's trust, 0 to 100
     */
    public int getTrustScore() {
        return trustScore;
    }

    /**
     * Sets the host's trust, 0 to 100.
     *
     * @param trustScore the host's trust, 0 to 100
     */
    public void setTrustScore(int trustScore) {
        this.trustScore = trustScore;
    }

    /**
     * Turns taken in this run.
     *
     * @return turns taken in this run
     */
    public int getTurnCount() {
        return turnCount;
    }

    /**
     * Sets turns taken in this run.
     *
     * @param turnCount turns taken in this run
     */
    public void setTurnCount(int turnCount) {
        this.turnCount = turnCount;
    }

    /**
     * The floor as the host believes it.
     *
     * @return the floor as the host believes it
     */
    public FloorDto getFloor() {
        return floor;
    }

    /**
     * Sets the floor as the host believes it.
     *
     * @param floor the floor as the host believes it
     */
    public void setFloor(FloorDto floor) {
        this.floor = floor;
    }

    /**
     * The characters the parasite can see.
     *
     * @return the characters the parasite can see
     */
    public List<EntityDto> getVisibleEntities() {
        return visibleEntities;
    }

    /**
     * Sets the characters the parasite can see.
     *
     * @param visibleEntities the characters the parasite can see
     */
    public void setVisibleEntities(List<EntityDto> visibleEntities) {
        this.visibleEntities = (visibleEntities != null) ? new ArrayList<>(visibleEntities) : new ArrayList<>();
    }

    /**
     * The run's message log.
     *
     * @return the run's message log
     */
    public List<String> getEventLog() {
        return eventLog;
    }

    /**
     * Sets the run's message log.
     *
     * @param eventLog the run's message log
     */
    public void setEventLog(List<String> eventLog) {
        this.eventLog = (eventLog != null) ? new ArrayList<>(eventLog) : new ArrayList<>();
    }

    /**
     * Whether the floor has just been completed.
     *
     * @return whether the floor has just been completed
     */
    public boolean isFloorComplete() {
        return isFloorComplete;
    }

    /**
     * Sets whether the floor has just been completed.
     *
     * @param floorComplete whether the floor has just been completed
     */
    public void setFloorComplete(boolean floorComplete) {
        isFloorComplete = floorComplete;
    }

    /**
     * Whether the run has ended.
     *
     * @return whether the run has ended
     */
    public boolean isGameOver() {
        return isGameOver;
    }

    /**
     * Sets whether the run has ended.
     *
     * @param gameOver whether the run has ended
     */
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

    public int getAbilityCooldown() {
        return abilityCooldown;
    }

    public void setAbilityCooldown(int abilityCooldown) {
        this.abilityCooldown = Math.max(0, abilityCooldown);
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
