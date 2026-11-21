package com.viscera.dal.dao;

import com.viscera.api.dto.LeaderboardEntryDto;
import com.viscera.exception.DatabaseException;
import com.viscera.orm.entity.FloorStatEntity;
import com.viscera.orm.entity.GameRunEntity;
import com.viscera.orm.entity.PossessionEntity;
import com.viscera.orm.entity.RunRelicEntity;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Data Access Object interface for run history, atomic run persistence, and analytics per GDD §8.6 and plan.md §2.1.3.
 */
public interface RunDao {

    /**
     * Atomically persists a completed run and all its associated floor stats, host possessions,
     * and acquired relics across 4 tables in a single transaction (ANS-06).
     *
     * <p>Guarantees all-or-nothing atomicity via explicit JDBC transaction control and automatic rollback.</p>
     *
     * @param run parent game run entity
     * @param floorStats list of per-floor statistics
     * @param possessions list of host possession records
     * @param relics list of relics obtained
     * @throws DatabaseException on database error, triggering automatic transaction rollback
     */
    void saveCompletedRun(GameRunEntity run,
                          List<FloorStatEntity> floorStats,
                          List<PossessionEntity> possessions,
                          List<RunRelicEntity> relics) throws DatabaseException;

    /**
     * Retrieves the top scoring completed runs for global leaderboard rankings.
     *
     * @param limit maximum entries to retrieve
     * @return ranked list of LeaderboardEntryDto objects
     * @throws DatabaseException on database access error
     */
    List<LeaderboardEntryDto> getTopScores(int limit) throws DatabaseException;

    /**
     * Retrieves a player's run history ordered by most recent first.
     *
     * @param playerId associated player profile identifier
     * @return list of personal LeaderboardEntryDto records
     * @throws DatabaseException on database access error
     */
    List<LeaderboardEntryDto> getPlayerHistory(String playerId) throws DatabaseException;

    /**
     * Finds a game run record by its unique identifier.
     *
     * @param runId unique run identifier
     * @return Optional containing GameRunEntity if found, otherwise empty
     * @throws DatabaseException on database access error
     */
    Optional<GameRunEntity> findById(String runId) throws DatabaseException;

    /**
     * Computes aggregate analytics across all host possessions: pick rate, average turns held,
     * damage absorbed, and forced ejection rates per host type.
     *
     * @return map of aggregate metrics per host type
     * @throws DatabaseException on database access error
     */
    Map<String, Object> getHostUsageStats() throws DatabaseException;
}
