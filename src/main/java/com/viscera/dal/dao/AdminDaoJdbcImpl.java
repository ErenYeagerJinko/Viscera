package com.viscera.dal.dao;

import com.viscera.dal.connection.ConnectionPool;
import com.viscera.exception.DatabaseException;
import com.viscera.orm.entity.AdminAccountEntity;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;

/**
 * Plain JDBC implementation of {@link AdminDao} per GDD §8.6 and plan.md §2.1.3.
 *
 * <p>Executes queries against the {@code admin_account} table for authentication and audit tracking.</p>
 */
public class AdminDaoJdbcImpl implements AdminDao {

    private final DataSource dataSource;

    public AdminDaoJdbcImpl() {
        this(ConnectionPool.getDataSource());
    }

    public AdminDaoJdbcImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public Optional<AdminAccountEntity> findByUsername(String username) throws DatabaseException {
        String sql = "SELECT admin_id, username, password_hash, salt, last_login " +
                "FROM admin_account WHERE username = ?;";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRowToEntity(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to find administrator by username: " + username, e);
        }
    }

    @Override
    public Optional<AdminAccountEntity> findById(String adminId) throws DatabaseException {
        String sql = "SELECT admin_id, username, password_hash, salt, last_login " +
                "FROM admin_account WHERE admin_id = ?;";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, adminId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRowToEntity(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to find administrator by ID: " + adminId, e);
        }
    }

    @Override
    public void insertAdmin(AdminAccountEntity admin) throws DatabaseException {
        Objects.requireNonNull(admin, "admin must not be null");

        String sql = "INSERT INTO admin_account (admin_id, username, password_hash, salt, last_login) " +
                "VALUES (?, ?, ?, ?, ?);";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, admin.getAdminId());
            pstmt.setString(2, admin.getUsername());
            pstmt.setString(3, admin.getPasswordHash());
            pstmt.setString(4, admin.getSalt());
            pstmt.setString(5, admin.getLastLogin());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to insert administrator account: " + admin.getUsername(), e);
        }
    }

    @Override
    public void updateLastLogin(String adminId, String lastLogin) throws DatabaseException {
        String sql = "UPDATE admin_account SET last_login = ? WHERE admin_id = ?;";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, lastLogin);
            pstmt.setString(2, adminId);
            int updated = pstmt.executeUpdate();
            if (updated == 0) {
                throw new DatabaseException("No administrator account found to update for ID: " + adminId);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update last login for administrator: " + adminId, e);
        }
    }

    private AdminAccountEntity mapRowToEntity(ResultSet rs) throws SQLException {
        return new AdminAccountEntity(
                rs.getString("admin_id"),
                rs.getString("username"),
                rs.getString("password_hash"),
                rs.getString("salt"),
                rs.getString("last_login")
        );
    }
}
