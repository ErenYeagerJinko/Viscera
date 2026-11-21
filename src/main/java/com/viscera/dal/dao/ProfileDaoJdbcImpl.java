package com.viscera.dal.dao;

import com.viscera.dal.connection.ConnectionPool;
import com.viscera.dal.dto.PlayerDto;
import com.viscera.exception.DatabaseException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Plain JDBC implementation of {@link ProfileDao} per GDD §8.6 and plan.md §2.1.3.
 *
 * <p>Executes optimized queries against the {@code player} and {@code setting} tables
 * with automatic transaction control and foreign key cascading.</p>
 */
public class ProfileDaoJdbcImpl implements ProfileDao {

    private final DataSource dataSource;

    public ProfileDaoJdbcImpl() {
        this(ConnectionPool.getDataSource());
    }

    public ProfileDaoJdbcImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public Optional<PlayerDto> findById(String playerId) throws DatabaseException {
        String sql = "SELECT p.player_id, p.username, p.created_at, " +
                "s.volume, s.key_bindings_json, s.colorblind_mode, s.reduced_motion " +
                "FROM player p " +
                "LEFT JOIN setting s ON p.player_id = s.player_id " +
                "WHERE p.player_id = ?;";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, playerId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRowToPlayerDto(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to find player by ID: " + playerId, e);
        }
    }

    @Override
    public Optional<PlayerDto> findByUsername(String username) throws DatabaseException {
        String sql = "SELECT p.player_id, p.username, p.created_at, " +
                "s.volume, s.key_bindings_json, s.colorblind_mode, s.reduced_motion " +
                "FROM player p " +
                "LEFT JOIN setting s ON p.player_id = s.player_id " +
                "WHERE p.username = ?;";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRowToPlayerDto(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to find player by username: " + username, e);
        }
    }

    @Override
    public List<PlayerDto> findAll() throws DatabaseException {
        String sql = "SELECT p.player_id, p.username, p.created_at, " +
                "s.volume, s.key_bindings_json, s.colorblind_mode, s.reduced_motion " +
                "FROM player p " +
                "LEFT JOIN setting s ON p.player_id = s.player_id " +
                "ORDER BY p.created_at DESC;";

        List<PlayerDto> results = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                results.add(mapRowToPlayerDto(rs));
            }
            return results;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to retrieve all player profiles", e);
        }
    }

    @Override
    public void insert(PlayerDto player) throws DatabaseException {
        Objects.requireNonNull(player, "player must not be null");

        String insertPlayerSql = "INSERT INTO player (player_id, username, created_at) VALUES (?, ?, ?);";
        String insertSettingSql = "INSERT INTO setting (player_id, volume, key_bindings_json, colorblind_mode, reduced_motion) " +
                "VALUES (?, ?, ?, ?, ?);";

        try (Connection conn = dataSource.getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            try {
                conn.setAutoCommit(false);

                try (PreparedStatement pstmt = conn.prepareStatement(insertPlayerSql)) {
                    pstmt.setString(1, player.getPlayerId());
                    pstmt.setString(2, player.getUsername());
                    pstmt.setString(3, player.getCreatedAt());
                    pstmt.executeUpdate();
                }

                try (PreparedStatement pstmt = conn.prepareStatement(insertSettingSql)) {
                    pstmt.setString(1, player.getPlayerId());
                    pstmt.setInt(2, player.getVolume());
                    pstmt.setString(3, player.getKeyBindingsJson());
                    pstmt.setInt(4, player.isColorblindMode() ? 1 : 0);
                    pstmt.setInt(5, player.isReducedMotion() ? 1 : 0);
                    pstmt.executeUpdate();
                }

                conn.commit();
            } catch (SQLException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
                throw new DatabaseException("Failed to insert player profile: " + player.getUsername(), e);
            } finally {
                conn.setAutoCommit(originalAutoCommit);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Connection error during player profile insertion", e);
        }
    }

    @Override
    public void update(PlayerDto player) throws DatabaseException {
        Objects.requireNonNull(player, "player must not be null");

        String updatePlayerSql = "UPDATE player SET username = ? WHERE player_id = ?;";
        String updateSettingSql = "UPDATE setting SET volume = ?, key_bindings_json = ?, " +
                "colorblind_mode = ?, reduced_motion = ? WHERE player_id = ?;";

        try (Connection conn = dataSource.getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            try {
                conn.setAutoCommit(false);

                try (PreparedStatement pstmt = conn.prepareStatement(updatePlayerSql)) {
                    pstmt.setString(1, player.getUsername());
                    pstmt.setString(2, player.getPlayerId());
                    pstmt.executeUpdate();
                }

                try (PreparedStatement pstmt = conn.prepareStatement(updateSettingSql)) {
                    pstmt.setInt(1, player.getVolume());
                    pstmt.setString(2, player.getKeyBindingsJson());
                    pstmt.setInt(3, player.isColorblindMode() ? 1 : 0);
                    pstmt.setInt(4, player.isReducedMotion() ? 1 : 0);
                    pstmt.setString(5, player.getPlayerId());
                    pstmt.executeUpdate();
                }

                conn.commit();
            } catch (SQLException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
                throw new DatabaseException("Failed to update player profile: " + player.getPlayerId(), e);
            } finally {
                conn.setAutoCommit(originalAutoCommit);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Connection error during player profile update", e);
        }
    }

    @Override
    public void delete(String playerId) throws DatabaseException {
        String sql = "DELETE FROM player WHERE player_id = ?;";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, playerId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete player profile: " + playerId, e);
        }
    }

    private PlayerDto mapRowToPlayerDto(ResultSet rs) throws SQLException {
        String playerId = rs.getString("player_id");
        String username = rs.getString("username");
        String createdAt = rs.getString("created_at");
        int volume = rs.getInt("volume");
        String keyBindingsJson = rs.getString("key_bindings_json");
        boolean colorblindMode = rs.getInt("colorblind_mode") == 1;
        boolean reducedMotion = rs.getInt("reduced_motion") == 1;

        return new PlayerDto(
                playerId,
                username,
                createdAt,
                volume,
                keyBindingsJson,
                colorblindMode,
                reducedMotion
        );
    }
}
