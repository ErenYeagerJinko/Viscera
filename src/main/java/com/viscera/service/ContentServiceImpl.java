package com.viscera.service;

import com.viscera.api.dto.ContentUpdateDto;
import com.viscera.dal.dao.ContentDao;
import com.viscera.dal.dao.ContentDaoJdbcImpl;
import com.viscera.exception.DatabaseException;
import com.viscera.exception.ResourceNotFoundException;
import com.viscera.exception.ValidationException;
import com.viscera.orm.entity.ContentDefinitionEntity;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Standard implementation of {@link ContentService} delegating to {@link ContentDao}
 * with validation and error translation per GDD §8.6 and plan.md §2.4.5.
 */
public class ContentServiceImpl implements ContentService {

    private final ContentDao contentDao;

    /**
     * Default constructor initializing with default JDBC DAO implementation.
     */
    public ContentServiceImpl() {
        this(new ContentDaoJdbcImpl());
    }

    /**
     * Dependency injection constructor for testing with mock or alternate DAOs.
     *
     * @param contentDao DAO instance for content operations
     */
    public ContentServiceImpl(ContentDao contentDao) {
        this.contentDao = Objects.requireNonNull(contentDao, "contentDao must not be null");
    }

    @Override
    public List<ContentDefinitionEntity> getAllContent() throws DatabaseException {
        return contentDao.getAllContent();
    }

    @Override
    public Optional<ContentDefinitionEntity> getContentByName(String name) throws ValidationException, DatabaseException {
        if (name == null || name.trim().isEmpty()) {
            throw new ValidationException("Content name cannot be null or empty");
        }
        return contentDao.findByName(name.trim().toUpperCase());
    }

    @Override
    public void updateContent(ContentUpdateDto update) throws ValidationException, ResourceNotFoundException, DatabaseException {
        if (update == null) {
            throw new ValidationException("ContentUpdateDto cannot be null");
        }
        if (update.getName() == null || update.getName().trim().isEmpty()) {
            throw new ValidationException("Content name cannot be null or empty");
        }
        if (update.getBaseHp() < 0) {
            throw new ValidationException("Base HP cannot be negative: " + update.getBaseHp());
        }
        if (update.getCooldown() < 0) {
            throw new ValidationException("Cooldown cannot be negative: " + update.getCooldown());
        }
        if (update.getAccuracy() < 0.0 || update.getAccuracy() > 1.0) {
            throw new ValidationException("Accuracy must be between 0.0 and 1.0: " + update.getAccuracy());
        }
        if (update.getCost() < 0) {
            throw new ValidationException("Cost cannot be negative: " + update.getCost());
        }

        String searchName = update.getName().trim().toUpperCase();
        Optional<ContentDefinitionEntity> existingOpt = contentDao.findByName(searchName);
        if (existingOpt.isEmpty()) {
            throw new ResourceNotFoundException("Content definition not found for name: " + update.getName());
        }

        ContentDefinitionEntity entity = existingOpt.get();
        entity.setBaseHp(update.getBaseHp());
        entity.setCooldown(update.getCooldown());
        entity.setAccuracy(update.getAccuracy());
        entity.setCost(update.getCost());

        contentDao.updateContent(entity);
    }
}
