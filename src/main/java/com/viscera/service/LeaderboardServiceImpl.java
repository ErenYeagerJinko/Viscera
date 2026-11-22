package com.viscera.service;

import com.viscera.api.dto.LeaderboardEntryDto;
import com.viscera.dal.dao.RunDao;
import com.viscera.dal.dao.RunDaoJdbcImpl;
import com.viscera.exception.DatabaseException;
import com.viscera.exception.ValidationException;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Standard implementation of {@link LeaderboardService} delegating to {@link RunDao}
 * with validation and error translation per GDD §8.6 and plan.md §2.4.3.
 */
public class LeaderboardServiceImpl implements LeaderboardService {

    private final RunDao runDao;

    /**
     * Default constructor initializing with default JDBC DAO implementation.
     */
    public LeaderboardServiceImpl() {
        this(new RunDaoJdbcImpl());
    }

    /**
     * Dependency injection constructor for testing with mock or alternate DAOs.
     *
     * @param runDao DAO instance for run operations
     */
    public LeaderboardServiceImpl(RunDao runDao) {
        this.runDao = Objects.requireNonNull(runDao, "runDao must not be null");
    }

    @Override
    public List<LeaderboardEntryDto> getGlobalLeaderboard(int limit) throws ValidationException, DatabaseException {
        if (limit <= 0) {
            throw new ValidationException("Leaderboard limit must be greater than zero");
        }
        return runDao.getTopScores(limit);
    }

    @Override
    public List<LeaderboardEntryDto> getPlayerHistory(String playerId) throws ValidationException, DatabaseException {
        if (playerId == null || playerId.trim().isEmpty()) {
            throw new ValidationException("Player ID cannot be null or empty");
        }
        return runDao.getPlayerHistory(playerId.trim());
    }

    @Override
    public Map<String, Object> getAnalytics() throws DatabaseException {
        return runDao.getHostUsageStats();
    }
}
