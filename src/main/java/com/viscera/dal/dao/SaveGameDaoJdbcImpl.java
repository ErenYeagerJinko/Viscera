package com.viscera.dal.dao;

import com.viscera.dal.connection.ConnectionPool;
import com.viscera.exception.DatabaseException;
import com.viscera.orm.entity.SaveGameEntity;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Plain JDBC implementation of {@link SaveGameDao} per GDD §8.6 and plan.md §2.1.3.
 *
 * <p>Handles direct binary BLOB reading and writing using {@code getBytes()} and {@code setBytes()}
 * to guarantee native compatibility with the SQLite storage engine.</p>
 */
public class SaveGameDaoJdbcImpl implements SaveGameDao {

    private final DataSource dataSource;

    public SaveGameDaoJdbcImpl() {
        this(ConnectionPool.getDataSource());
    }

    public SaveGameDaoJdbcImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public void saveSnapshot(String playerId, byte[] snapshotData, int generatorVersion) throws DatabaseException {
        Objects.requireNonNull(playerId, "playerId must not be null");
        Objects.requireNonNull(snapshotData, "snapshotData must not be null");

        String saveId = UUID.randomUUID().toString();
        String updatedAt = Instant.now().toString();

        String sql = "INSERT INTO save_game (save_id, player_id, snapshot_bytes, generator_version, updated_at) " +
                "VALUES (?, ?, ?, ?, ?) " +
                "ON CONFLICT(player_id) DO UPDATE SET " +
                "snapshot_bytes = excluded.snapshot_bytes, " +
                "generator_version = excluded.generator_version, " +
                "updated_at = excluded.updated_at;";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, saveId);
            pstmt.setString(2, playerId);
            pstmt.setBytes(3, snapshotData);
            pstmt.setInt(4, generatorVersion);
            pstmt.setString(5, updatedAt);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to save snapshot for player: " + playerId, e);
        }
    }

    @Override
    public Optional<byte[]> loadSnapshot(String playerId) throws DatabaseException {
        String sql = "SELECT snapshot_bytes FROM save_game WHERE player_id = ?;";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, playerId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    byte[] bytes = rs.getBytes("snapshot_bytes");
                    return Optional.ofNullable(bytes);
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to load snapshot for player: " + playerId, e);
        }
    }

    @Override
    public Optional<SaveGameEntity> findByPlayerId(String playerId) throws DatabaseException {
        String sql = "SELECT save_id, player_id, snapshot_bytes, generator_version, updated_at " +
                "FROM save_game WHERE player_id = ?;";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, playerId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    SaveGameEntity entity = new SaveGameEntity(
                            rs.getString("save_id"),
                            rs.getString("player_id"),
                            rs.getBytes("snapshot_bytes"),
                            rs.getInt("generator_version"),
                            rs.getString("updated_at")
                    );
                    return Optional.of(entity);
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to find save game entity for player: " + playerId, e);
        }
    }

    @Override
    public boolean hasActiveSave(String playerId) throws DatabaseException {
        String sql = "SELECT 1 FROM save_game WHERE player_id = ? LIMIT 1;";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, playerId);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to check active save status for player: " + playerId, e);
        }
    }

    @Override
    public void deleteSnapshot(String playerId) throws DatabaseException {
        String sql = "DELETE FROM save_game WHERE player_id = ?;";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, playerId);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete snapshot for player: " + playerId, e);
        }
    }
}
