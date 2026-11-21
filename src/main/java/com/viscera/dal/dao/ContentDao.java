package com.viscera.dal.dao;

import com.viscera.exception.DatabaseException;
import com.viscera.orm.entity.ContentDefinitionEntity;

import java.util.List;
import java.util.Optional;

/**
 * Data Access Object interface for managing balance metrics and content definitions per GDD §8.6 and plan.md §2.1.3.
 */
public interface ContentDao {

    /**
     * Retrieves all seeded and custom content balance definitions.
     *
     * @return list of all ContentDefinitionEntity records
     * @throws DatabaseException on database access error
     */
    List<ContentDefinitionEntity> getAllContent() throws DatabaseException;

    /**
     * Finds a content definition by its unique identifier.
     *
     * @param contentId unique content identifier
     * @return Optional containing ContentDefinitionEntity if found, otherwise empty
     * @throws DatabaseException on database access error
     */
    Optional<ContentDefinitionEntity> findById(String contentId) throws DatabaseException;

    /**
     * Finds a content definition by its unique in-game name.
     *
     * @param name content display name (e.g., "GUARD", "CRAWLER", "IRON_PLATING")
     * @return Optional containing ContentDefinitionEntity if found, otherwise empty
     * @throws DatabaseException on database access error
     */
    Optional<ContentDefinitionEntity> findByName(String name) throws DatabaseException;

    /**
     * Inserts a new content definition record.
     *
     * @param content entity to persist
     * @throws DatabaseException on database access error or uniqueness constraint violation
     */
    void insertContent(ContentDefinitionEntity content) throws DatabaseException;

    /**
     * Updates balance metrics (base HP, cooldown, accuracy, and cost) for an existing content definition.
     *
     * @param content updated content definition
     * @throws DatabaseException on database access error
     */
    void updateContent(ContentDefinitionEntity content) throws DatabaseException;
}
