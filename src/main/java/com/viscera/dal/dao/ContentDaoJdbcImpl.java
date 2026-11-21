package com.viscera.dal.dao;

import com.viscera.dal.connection.ConnectionPool;
import com.viscera.exception.DatabaseException;
import com.viscera.orm.entity.ContentDefinitionEntity;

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
 * Plain JDBC implementation of {@link ContentDao} per GDD §8.6 and plan.md §2.1.3.
 *
 * <p>Executes optimized queries against the {@code content_definition} table.</p>
 */
public class ContentDaoJdbcImpl implements ContentDao {

    private final DataSource dataSource;

    public ContentDaoJdbcImpl() {
        this(ConnectionPool.getDataSource());
    }

    public ContentDaoJdbcImpl(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource, "dataSource must not be null");
    }

    @Override
    public List<ContentDefinitionEntity> getAllContent() throws DatabaseException {
        String sql = "SELECT content_id, entity_type, name, base_hp, cooldown, accuracy, cost " +
                "FROM content_definition ORDER BY entity_type, name;";

        List<ContentDefinitionEntity> results = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql);
             ResultSet rs = pstmt.executeQuery()) {
            while (rs.next()) {
                results.add(mapRowToEntity(rs));
            }
            return results;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to retrieve content definitions", e);
        }
    }

    @Override
    public Optional<ContentDefinitionEntity> findById(String contentId) throws DatabaseException {
        String sql = "SELECT content_id, entity_type, name, base_hp, cooldown, accuracy, cost " +
                "FROM content_definition WHERE content_id = ?;";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, contentId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRowToEntity(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to find content definition by ID: " + contentId, e);
        }
    }

    @Override
    public Optional<ContentDefinitionEntity> findByName(String name) throws DatabaseException {
        String sql = "SELECT content_id, entity_type, name, base_hp, cooldown, accuracy, cost " +
                "FROM content_definition WHERE name = ?;";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, name);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRowToEntity(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to find content definition by name: " + name, e);
        }
    }

    @Override
    public void insertContent(ContentDefinitionEntity content) throws DatabaseException {
        Objects.requireNonNull(content, "content must not be null");

        String sql = "INSERT INTO content_definition (content_id, entity_type, name, base_hp, cooldown, accuracy, cost) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?);";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, content.getContentId());
            pstmt.setString(2, content.getEntityType());
            pstmt.setString(3, content.getName());
            pstmt.setInt(4, content.getBaseHp());
            pstmt.setInt(5, content.getCooldown());
            pstmt.setDouble(6, content.getAccuracy());
            pstmt.setInt(7, content.getCost());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to insert content definition: " + content.getName(), e);
        }
    }

    @Override
    public void updateContent(ContentDefinitionEntity content) throws DatabaseException {
        Objects.requireNonNull(content, "content must not be null");

        String sql = "UPDATE content_definition SET base_hp = ?, cooldown = ?, accuracy = ?, cost = ? " +
                "WHERE content_id = ?;";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, content.getBaseHp());
            pstmt.setInt(2, content.getCooldown());
            pstmt.setDouble(3, content.getAccuracy());
            pstmt.setInt(4, content.getCost());
            pstmt.setString(5, content.getContentId());
            int updated = pstmt.executeUpdate();
            if (updated == 0) {
                throw new DatabaseException("No content definition found to update for ID: " + content.getContentId());
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update content definition: " + content.getContentId(), e);
        }
    }

    private ContentDefinitionEntity mapRowToEntity(ResultSet rs) throws SQLException {
        return new ContentDefinitionEntity(
                rs.getString("content_id"),
                rs.getString("entity_type"),
                rs.getString("name"),
                rs.getInt("base_hp"),
                rs.getInt("cooldown"),
                rs.getDouble("accuracy"),
                rs.getInt("cost")
        );
    }
}
