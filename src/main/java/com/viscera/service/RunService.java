package com.viscera.service;

import com.viscera.api.dto.CommandRequest;
import com.viscera.api.dto.CreateRunRequest;
import com.viscera.api.dto.RunResponse;
import com.viscera.exception.AbilityCooldownException;
import com.viscera.exception.DatabaseException;
import com.viscera.exception.LieThresholdNotMetException;
import com.viscera.exception.ResourceNotFoundException;
import com.viscera.exception.RunNotFoundException;
import com.viscera.exception.SnapshotException;
import com.viscera.exception.ValidationException;

/**
 * Service contract orchestrating authoritative game run lifecycle, turn simulation,
 * in-memory session management, and persistent run completion per GDD §8.6 and plan.md §2.4.1.
 */
public interface RunService {

    /**
     * Instantiates a new roguelike game run session.
     * Generates floor 1, initializes in-memory TurnEngine state, and returns the initial authoritative view.
     *
     * @param req run creation parameters (seed, playerId, selectedHostType, isGuest)
     * @return initial RunResponse containing floor tiles, entities, and status
     * @throws ValidationException if request parameters are missing or invalid
     * @throws DatabaseException   if initial state persistence encounters a database error
     */
    RunResponse startNewRun(CreateRunRequest req) throws ValidationException, DatabaseException;

    /**
     * Validates and executes a player turn action against the authoritative turn engine.
     *
     * @param runId active game run session identifier
     * @param req   player action command (MOVE, SKIP, EJECT, ABILITY, RECALL)
     * @return updated authoritative RunResponse reflecting post-turn state
     * @throws RunNotFoundException if runId does not match an active session
     * @throws ValidationException  if command arguments are invalid
     * @throws DatabaseException    if snapshot auto-save fails
     * @throws AbilityCooldownException     if the host's ability isn't ready
     * @throws LieThresholdNotMetException  if the player tries to eject before catching enough lies
     */
    RunResponse processCommand(String runId, CommandRequest req)
            throws RunNotFoundException, ValidationException, DatabaseException,
            AbilityCooldownException, LieThresholdNotMetException;

    /**
     * Terminates an active game run session, calculates final score breakdown,
     * and atomically persists all run metrics and child records across 4 database tables.
     *
     * @param runId     active run session identifier
     * @param completed whether the run concluded via dungeon completion (true) or death/surrender (false)
     * @throws RunNotFoundException if runId is not found
     * @throws ValidationException  if runId is null or blank
     * @throws DatabaseException    if database persistence fails
     */
    void endRun(String runId, boolean completed)
            throws RunNotFoundException, ValidationException, DatabaseException;

    /**
     * Takes the relic the player chose after clearing a floor; it lasts for the rest of the run
     * (GDD 4.4).
     *
     * @param runId     active run id
     * @param relicType one of the relic type names, for example {@code IRON_PLATING}
     * @return the run's current view
     * @throws RunNotFoundException if the run doesn't exist
     * @throws ValidationException  if the relic type is unknown
     */
    default RunResponse chooseRelic(String runId, String relicType)
            throws RunNotFoundException, ValidationException {
        throw new ValidationException("Relics aren't supported by this service.");
    }

    /**
     * Retrieves the current authoritative state of an active run without advancing a turn.
     *
     * @param runId active run session identifier
     * @return current RunResponse
     * @throws RunNotFoundException if runId is not found
     * @throws ValidationException  if runId is invalid
     */
    RunResponse getRunState(String runId) throws RunNotFoundException, ValidationException;

    /**
     * Checks if a run session is actively managed in memory.
     *
     * @param runId run session identifier
     * @return true if an active session exists
     */
    boolean hasActiveRun(String runId);

    /**
     * Saves an active run in its player's save slot and closes it ("save and quit").
     * The slot holds one run; saving again replaces it. Guest runs can't be saved.
     *
     * @param runId active run session identifier
     * @throws RunNotFoundException if runId is not found
     * @throws ValidationException  if runId is invalid or the run is a guest run
     * @throws DatabaseException    if the save slot can't be written
     * @throws SnapshotException    if the run can't be turned into a snapshot
     */
    void saveRun(String runId)
            throws RunNotFoundException, ValidationException, DatabaseException, SnapshotException;

    /**
     * Saves a checkpoint of an active run without closing it, so the player can keep playing.
     *
     * @param runId active run identifier
     */
    default void saveCheckpoint(String runId)
            throws RunNotFoundException, ValidationException, DatabaseException, SnapshotException {
        saveRun(runId);
    }

    /**
     * Resumes the run saved for a player under a new run id. The save slot is used up,
     * so a run can't be reloaded again and again to undo mistakes.
     *
     * @param playerId profile whose saved run to resume
     * @return the view of the resumed run
     * @throws ResourceNotFoundException if the player has no saved run
     * @throws ValidationException       if playerId is invalid
     * @throws DatabaseException         if the save slot can't be read
     * @throws SnapshotException         if the save is damaged or from another game version
     */
    RunResponse resumeRun(String playerId)
            throws ResourceNotFoundException, ValidationException, DatabaseException, SnapshotException;
}
