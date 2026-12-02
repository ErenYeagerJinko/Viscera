package com.viscera.orm.repository;

import com.viscera.dal.dao.RunDao;

/**
 * Hibernate ORM repository contract for {@link com.viscera.orm.entity.GameRunEntity}
 * and its cascaded floor stats, possessions, and relic records.
 */
public interface GameRunRepository extends RunDao {
}
