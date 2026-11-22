package com.viscera.service;

import com.viscera.api.dto.ContentUpdateDto;
import com.viscera.exception.DatabaseException;
import com.viscera.exception.ResourceNotFoundException;
import com.viscera.exception.ValidationException;
import com.viscera.orm.entity.ContentDefinitionEntity;

import java.util.List;
import java.util.Optional;

/**
 * Service contract for querying and updating game content definitions (hosts, enemies, relics)
 * per GDD §8.6 and plan.md §2.4.5.
 */
public interface ContentService {

    /**
     * Retrieves all seeded and customized content balance definitions.
     *
     * @return list of all ContentDefinitionEntity records
     * @throws DatabaseException if a database access error occurs
     */
    List<ContentDefinitionEntity> getAllContent() throws DatabaseException;

    /**
     * Finds a content balance definition by its unique in-game name.
     *
     * @param name content name (e.g., "GUARD", "CRAWLER", "IRON_PLATING")
     * @return Optional containing ContentDefinitionEntity if found, otherwise empty
     * @throws ValidationException if name is null or blank
     * @throws DatabaseException   if a database access error occurs
     */
    Optional<ContentDefinitionEntity> getContentByName(String name) throws ValidationException, DatabaseException;

    /**
     * Updates balance metrics for an existing content definition.
     *
     * @param update content balance modifications
     * @throws ValidationException       if metrics or names are invalid
     * @throws ResourceNotFoundException if no matching content definition exists
     * @throws DatabaseException        if a database access error occurs
     */
    void updateContent(ContentUpdateDto update) throws ValidationException, ResourceNotFoundException, DatabaseException;
}
