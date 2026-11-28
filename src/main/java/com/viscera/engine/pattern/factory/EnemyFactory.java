package com.viscera.engine.pattern.factory;

import com.viscera.engine.model.BomberEnemy;
import com.viscera.engine.model.CrawlerEnemy;
import com.viscera.engine.model.Enemy;
import com.viscera.engine.model.HunterEnemy;
import com.viscera.engine.model.LeechEnemy;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.SentryEnemy;
import com.viscera.engine.model.SpitterEnemy;
import com.viscera.engine.model.TankEnemy;
import com.viscera.engine.model.WardenBossEnemy;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Objects;

/**
 * Factory Method pattern implementation for instantiating Enemy adversaries.
 * Maps procedural generation tokens to concrete AI enemy subclasses.
 */
public class EnemyFactory implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String CRAWLER = "CRAWLER";
    public static final String SENTRY = "SENTRY";
    public static final String BOMBER = "BOMBER";
    public static final String HUNTER = "HUNTER";
    public static final String LEECH = "LEECH";
    public static final String SPITTER = "SPITTER";
    public static final String TANK = "TANK";
    public static final String WARDEN = "WARDEN";

    public static final List<String> AVAILABLE_TYPES = List.of(
            CRAWLER, SENTRY, BOMBER, HUNTER, LEECH, SPITTER, TANK, WARDEN);

    public EnemyFactory() {
    }

    /**
     * Instantiates a concrete Enemy adversary based on type identifier and coordinate position.
     *
     * @param enemyType case-insensitive enemy type name (Crawler, Sentry, Bomber, Hunter, Warden)
     * @param pos       initial grid position
     * @return concrete Enemy subclass
     * @throws IllegalArgumentException if enemyType is unrecognized or pos is null
     */
    public Enemy createEnemy(String enemyType, Position pos) {
        Objects.requireNonNull(pos, "Position must not be null");
        if (enemyType == null) {
            throw new IllegalArgumentException("Enemy type must not be null");
        }

        String normalized = normalizeEnemyType(enemyType);
        return switch (normalized) {
            case CRAWLER -> new CrawlerEnemy(pos);
            case SENTRY -> new SentryEnemy(pos);
            case BOMBER -> new BomberEnemy(pos);
            case HUNTER -> new HunterEnemy(pos);
            case LEECH -> new LeechEnemy(pos);
            case SPITTER -> new SpitterEnemy(pos);
            case TANK -> new TankEnemy(pos);
            case WARDEN -> new WardenBossEnemy(pos);
            default -> throw new IllegalArgumentException("Unknown enemy type: " + enemyType);
        };
    }

    /**
     * Instantiates an Enemy adversary with explicit identifier and coordinate position.
     *
     * @param enemyType case-insensitive enemy type name
     * @param id        unique entity ID
     * @param pos       initial grid position
     * @return concrete Enemy subclass
     */
    public Enemy createEnemy(String enemyType, String id, Position pos) {
        Objects.requireNonNull(pos, "Position must not be null");
        if (enemyType == null) {
            throw new IllegalArgumentException("Enemy type must not be null");
        }
        String entityId = (id != null) ? id : (enemyType.toLowerCase() + "_" + System.identityHashCode(pos));

        String normalized = normalizeEnemyType(enemyType);
        return switch (normalized) {
            case CRAWLER -> new CrawlerEnemy(entityId, pos);
            case SENTRY -> new SentryEnemy(entityId, pos);
            case BOMBER -> new BomberEnemy(entityId, pos);
            case HUNTER -> new HunterEnemy(entityId, pos);
            case LEECH -> new LeechEnemy(entityId, pos);
            case SPITTER -> new SpitterEnemy(entityId, pos);
            case TANK -> new TankEnemy(entityId, pos);
            case WARDEN -> new WardenBossEnemy(entityId, pos);
            default -> throw new IllegalArgumentException("Unknown enemy type: " + enemyType);
        };
    }

    private static String normalizeEnemyType(String type) {
        String clean = type.trim().toUpperCase().replace("ENEMY", "").replace("BOSS", "");
        if ("THE WARDEN".equalsIgnoreCase(type.trim())) {
            return WARDEN;
        }
        return clean;
    }

    public static List<String> getAvailableTypes() {
        return AVAILABLE_TYPES;
    }

    public static boolean isValidEnemyType(String enemyType) {
        if (enemyType == null) {
            return false;
        }
        String normalized = normalizeEnemyType(enemyType);
        return AVAILABLE_TYPES.contains(normalized);
    }
}
