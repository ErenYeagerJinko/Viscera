package com.viscera.service;

import com.viscera.api.dto.LeaderboardEntryDto;
import com.viscera.exception.DatabaseException;
import com.viscera.exception.ValidationException;

import java.util.List;
import java.util.Map;

/**
 * Service contract for global rankings, player run history, and gameplay telemetry analytics
 * per GDD §8.6 and plan.md §2.4.3.
 */
public interface LeaderboardService {

    /**
     * Retrieves top-scoring completed runs across all players for global leaderboard display.
     *
     * @param limit maximum number of entries to return (must be greater than 0)
     * @return ranked list of LeaderboardEntryDto objects
     * @throws ValidationException if limit is less than or equal to 0
     * @throws DatabaseException   if a persistence error occurs
     */
    List<LeaderboardEntryDto> getGlobalLeaderboard(int limit) throws ValidationException, DatabaseException;

    /**
     * Retrieves past run attempts and best records for a specific player profile.
     *
     * @param playerId unique player identifier
     * @return chronological list of personal LeaderboardEntryDto records
     * @throws ValidationException if playerId is null or empty
     * @throws DatabaseException   if a persistence error occurs
     */
    List<LeaderboardEntryDto> getPlayerHistory(String playerId) throws ValidationException, DatabaseException;

    /**
     * Aggregates telemetry across all host possessions: pick rates, survivability,
     * average turns held, and forced ejection frequencies.
     *
     * @return map of aggregate analytical metrics grouped by host type
     * @throws DatabaseException if a persistence error occurs
     */
    Map<String, Object> getAnalytics() throws DatabaseException;
}
