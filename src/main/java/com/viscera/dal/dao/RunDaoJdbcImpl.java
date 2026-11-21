package com.viscera.dal.dao;

import com.viscera.api.dto.LeaderboardEntryDto;
import com.viscera.dal.connection.ConnectionPool;
import com.viscera.exception.DatabaseException;
import com.viscera.orm.entity.FloorStatEntity;
import com.viscera.orm.entity.GameRunEntity;
import com.viscera.orm.entity.PlayerEntity;
import com.viscera.orm.entity.PossessionEntity;
import com.viscera.orm.entity.RunRelicEntity;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Plain JDBC implementation of {@link RunDao} per GDD §8.6, plan.md §2.1.3, and task ANS-06.
 *
 * <p>Implements atomic multi-table transaction batch persistence with automatic rollback,
 * high-performance leaderboard queries, and host usage analytics.</p>
 */
public class RunDaoJdbcImpl implements RunDao {

    private final DataSource dataSource;

    public RunDaoJdbcImpl() {
        this(ConnectionPool.getDataSource());
    }

    public RunDaoJdbcImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public void saveCompletedRun(GameRunEntity run,
                                 List<FloorStatEntity> floorStats,
                                 List<PossessionEntity> possessions,
                                 List<RunRelicEntity> relics) throws DatabaseException {
        Objects.requireNonNull(run, "run must not be null");

        String insertRunSql = "INSERT INTO game_run (run_id, player_id, seed, total_score, " +
                "floors_cleared, total_lies_caught, is_completed, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?);";

        String insertFloorStatSql = "INSERT INTO floor_stat (floor_stat_id, run_id, floor_number, " +
                "turns_taken, par_turns, lies_caught, score) VALUES (?, ?, ?, ?, ?, ?, ?);";

        String insertPossessionSql = "INSERT INTO possession (possession_id, run_id, host_type, " +
                "turns_held, damage_absorbed, ejected) VALUES (?, ?, ?, ?, ?, ?);";

        String insertRelicSql = "INSERT INTO run_relic (run_relic_id, run_id, relic_type, acquired_floor) " +
                "VALUES (?, ?, ?, ?);";

        try (Connection conn = dataSource.getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            try {
                conn.setAutoCommit(false);

                // 1. Insert parent game_run record
                try (PreparedStatement pstmt = conn.prepareStatement(insertRunSql)) {
                    pstmt.setString(1, run.getRunId());
                    pstmt.setString(2, run.getPlayer() != null ? run.getPlayer().getPlayerId() : null);
                    pstmt.setLong(3, run.getSeed());
                    pstmt.setInt(4, run.getTotalScore());
                    pstmt.setInt(5, run.getFloorsCleared());
                    pstmt.setInt(6, run.getTotalLiesCaught());
                    pstmt.setInt(7, run.isCompleted() ? 1 : 0);
                    pstmt.setString(8, run.getCreatedAt());
                    pstmt.executeUpdate();
                }

                // 2. Batch insert floor statistics
                if (floorStats != null && !floorStats.isEmpty()) {
                    try (PreparedStatement pstmt = conn.prepareStatement(insertFloorStatSql)) {
                        for (FloorStatEntity fs : floorStats) {
                            pstmt.setString(1, fs.getFloorStatId());
                            pstmt.setString(2, run.getRunId());
                            pstmt.setInt(3, fs.getFloorNumber());
                            pstmt.setInt(4, fs.getTurnsTaken());
                            pstmt.setInt(5, fs.getParTurns());
                            pstmt.setInt(6, fs.getLiesCaught());
                            pstmt.setInt(7, fs.getScore());
                            pstmt.addBatch();
                        }
                        pstmt.executeBatch();
                    }
                }

                // 3. Batch insert host possessions
                if (possessions != null && !possessions.isEmpty()) {
                    try (PreparedStatement pstmt = conn.prepareStatement(insertPossessionSql)) {
                        for (PossessionEntity p : possessions) {
                            pstmt.setString(1, p.getPossessionId());
                            pstmt.setString(2, run.getRunId());
                            pstmt.setString(3, p.getHostType());
                            pstmt.setInt(4, p.getTurnsHeld());
                            pstmt.setInt(5, p.getDamageAbsorbed());
                            pstmt.setInt(6, p.isEjected() ? 1 : 0);
                            pstmt.addBatch();
                        }
                        pstmt.executeBatch();
                    }
                }

                // 4. Batch insert acquired relics
                if (relics != null && !relics.isEmpty()) {
                    try (PreparedStatement pstmt = conn.prepareStatement(insertRelicSql)) {
                        for (RunRelicEntity r : relics) {
                            pstmt.setString(1, r.getRunRelicId());
                            pstmt.setString(2, run.getRunId());
                            pstmt.setString(3, r.getRelicType());
                            pstmt.setInt(4, r.getAcquiredFloor());
                            pstmt.addBatch();
                        }
                        pstmt.executeBatch();
                    }
                }

                conn.commit();
            } catch (SQLException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
                throw new DatabaseException("Failed to atomically persist completed run: " + run.getRunId(), e);
            } finally {
                conn.setAutoCommit(originalAutoCommit);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Connection error during atomic run persistence", e);
        }
    }

    @Override
    public List<LeaderboardEntryDto> getTopScores(int limit) throws DatabaseException {
        int max = limit > 0 ? limit : 50;
        String sql = "SELECT r.run_id, COALESCE(p.username, 'Guest') AS username, " +
                "r.total_score, r.floors_cleared, r.total_lies_caught, r.seed, " +
                "r.is_completed, r.created_at " +
                "FROM game_run r " +
                "LEFT JOIN player p ON r.player_id = p.player_id " +
                "WHERE r.is_completed = 1 " +
                "ORDER BY r.total_score DESC, r.floors_cleared DESC, r.created_at ASC " +
                "LIMIT ?;";

        List<LeaderboardEntryDto> leaderboard = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, max);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    leaderboard.add(mapRowToLeaderboardEntry(rs));
                }
            }
            return leaderboard;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query leaderboard top scores", e);
        }
    }

    @Override
    public List<LeaderboardEntryDto> getPlayerHistory(String playerId) throws DatabaseException {
        String sql = "SELECT r.run_id, COALESCE(p.username, 'Guest') AS username, " +
                "r.total_score, r.floors_cleared, r.total_lies_caught, r.seed, " +
                "r.is_completed, r.created_at " +
                "FROM game_run r " +
                "LEFT JOIN player p ON r.player_id = p.player_id " +
                "WHERE r.player_id = ? " +
                "ORDER BY r.created_at DESC;";

        List<LeaderboardEntryDto> history = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, playerId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    history.add(mapRowToLeaderboardEntry(rs));
                }
            }
            return history;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query run history for player: " + playerId, e);
        }
    }

    @Override
    public Optional<GameRunEntity> findById(String runId) throws DatabaseException {
        String sql = "SELECT run_id, player_id, seed, total_score, floors_cleared, " +
                "total_lies_caught, is_completed, created_at FROM game_run WHERE run_id = ?;";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, runId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    GameRunEntity entity = new GameRunEntity();
                    entity.setRunId(rs.getString("run_id"));
                    String playerId = rs.getString("player_id");
                    if (playerId != null) {
                        PlayerEntity player = new PlayerEntity();
                        player.setPlayerId(playerId);
                        entity.setPlayer(player);
                    }
                    entity.setSeed(rs.getLong("seed"));
                    entity.setTotalScore(rs.getInt("total_score"));
                    entity.setFloorsCleared(rs.getInt("floors_cleared"));
                    entity.setTotalLiesCaught(rs.getInt("total_lies_caught"));
                    entity.setCompleted(rs.getInt("is_completed") == 1);
                    entity.setCreatedAt(rs.getString("created_at"));
                    return Optional.of(entity);
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to find game run by ID: " + runId, e);
        }
    }

    @Override
    public Map<String, Object> getHostUsageStats() throws DatabaseException {
        String aggregateSql = "SELECT host_type, " +
                "COUNT(*) AS total_possessions, " +
                "ROUND(AVG(turns_held), 2) AS avg_turns_held, " +
                "ROUND(AVG(damage_absorbed), 2) AS avg_damage_absorbed, " +
                "SUM(CASE WHEN ejected = 1 THEN 1 ELSE 0 END) AS total_ejections " +
                "FROM possession " +
                "GROUP BY host_type;";

        String countTotalSql = "SELECT COUNT(*) FROM possession;";

        Map<String, Object> stats = new LinkedHashMap<>();
        Map<String, Object> hostBreakdown = new LinkedHashMap<>();

        try (Connection conn = dataSource.getConnection()) {
            int totalPossessionsAll = 0;
            try (PreparedStatement pstmt = conn.prepareStatement(countTotalSql);
                 ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    totalPossessionsAll = rs.getInt(1);
                }
            }
            stats.put("totalPossessions", totalPossessionsAll);

            try (PreparedStatement pstmt = conn.prepareStatement(aggregateSql);
                 ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    String hostType = rs.getString("host_type");
                    int count = rs.getInt("total_possessions");
                    double avgTurns = rs.getDouble("avg_turns_held");
                    double avgDamage = rs.getDouble("avg_damage_absorbed");
                    int ejections = rs.getInt("total_ejections");

                    double pickRate = totalPossessionsAll > 0 ? (count * 100.0 / totalPossessionsAll) : 0.0;

                    Map<String, Object> hostData = new LinkedHashMap<>();
                    hostData.put("totalPossessions", count);
                    hostData.put("avgTurnsHeld", avgTurns);
                    hostData.put("avgDamageAbsorbed", avgDamage);
                    hostData.put("totalEjections", ejections);
                    hostData.put("pickRatePercentage", Math.round(pickRate * 10.0) / 10.0);

                    hostBreakdown.put(hostType, hostData);
                }
            }
            stats.put("hosts", hostBreakdown);
            return stats;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to compute host usage statistics", e);
        }
    }

    private LeaderboardEntryDto mapRowToLeaderboardEntry(ResultSet rs) throws SQLException {
        return new LeaderboardEntryDto(
                rs.getString("run_id"),
                rs.getString("username"),
                rs.getInt("total_score"),
                rs.getInt("floors_cleared"),
                rs.getInt("total_lies_caught"),
                rs.getLong("seed"),
                rs.getInt("is_completed") == 1,
                rs.getString("created_at")
        );
    }
}
