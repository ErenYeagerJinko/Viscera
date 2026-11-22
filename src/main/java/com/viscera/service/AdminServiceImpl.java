package com.viscera.service;

import com.viscera.api.dto.ContentUpdateDto;
import com.viscera.dal.connection.ConnectionPool;
import com.viscera.dal.dao.AdminDao;
import com.viscera.dal.dao.AdminDaoJdbcImpl;
import com.viscera.dal.dao.ContentDao;
import com.viscera.dal.dao.ContentDaoJdbcImpl;
import com.viscera.exception.AuthenticationException;
import com.viscera.exception.DatabaseException;
import com.viscera.exception.ResourceNotFoundException;
import com.viscera.exception.ValidationException;
import com.viscera.orm.entity.ContentDefinitionEntity;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

/**
 * Standard implementation of {@link AdminService} integrating {@link AdminAuthService}
 * and {@link ContentService} per GDD §8.7 and plan.md §2.4.5.
 */
public class AdminServiceImpl implements AdminService {

    private final AdminAuthService adminAuthService;
    private final ContentService contentService;

    /**
     * Default constructor initializing with default service implementations.
     */
    public AdminServiceImpl() {
        this(new AdminAuthServiceImpl(), new ContentServiceImpl());
    }

    /**
     * Constructor accepting DAOs.
     *
     * @param adminDao   DAO instance for administrator accounts
     * @param contentDao DAO instance for content definitions
     */
    public AdminServiceImpl(AdminDao adminDao, ContentDao contentDao) {
        this(new AdminAuthServiceImpl(adminDao), new ContentServiceImpl(contentDao));
    }

    /**
     * Dependency injection constructor accepting component services.
     *
     * @param adminAuthService auth service instance
     * @param contentService   content service instance
     */
    public AdminServiceImpl(AdminAuthService adminAuthService, ContentService contentService) {
        this.adminAuthService = Objects.requireNonNull(adminAuthService, "adminAuthService must not be null");
        this.contentService = Objects.requireNonNull(contentService, "contentService must not be null");
    }

    @Override
    public boolean authenticate(String username, String password)
            throws AuthenticationException, ValidationException, DatabaseException {
        return adminAuthService.authenticate(username, password);
    }

    @Override
    public void registerAdmin(String username, String password)
            throws ValidationException, DatabaseException {
        adminAuthService.registerAdmin(username, password);
    }

    @Override
    public List<ContentDefinitionEntity> getAllContent() throws DatabaseException {
        return contentService.getAllContent();
    }

    @Override
    public void updateGameContent(ContentUpdateDto update)
            throws ValidationException, ResourceNotFoundException, DatabaseException {
        contentService.updateContent(update);
    }

    @Override
    public void purgeInvalidScore(String runId) throws ValidationException, DatabaseException {
        if (runId == null || runId.trim().isEmpty()) {
            throw new ValidationException("Run ID cannot be null or empty");
        }
        String sql = "DELETE FROM game_run WHERE run_id = ?";
        try (Connection conn = ConnectionPool.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, runId.trim());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to purge invalid run score for runId: " + runId, e);
        }
    }
}
