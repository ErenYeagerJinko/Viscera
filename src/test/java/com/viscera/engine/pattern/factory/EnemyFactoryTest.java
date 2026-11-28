package com.viscera.engine.pattern.factory;

import com.viscera.engine.model.BomberEnemy;
import com.viscera.engine.model.CrawlerEnemy;
import com.viscera.engine.model.Enemy;
import com.viscera.engine.model.HunterEnemy;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.SentryEnemy;
import com.viscera.engine.model.WardenBossEnemy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EnemyFactoryTest {

    private EnemyFactory factory;

    @BeforeEach
    void setUp() {
        factory = new EnemyFactory();
    }

    @Test
    @DisplayName("Should create all standard enemy types with default identifiers")
    void testCreateEnemyStandardTypes() {
        Position pos = new Position(2, 2);

        Enemy crawler = factory.createEnemy("CRAWLER", pos);
        assertInstanceOf(CrawlerEnemy.class, crawler);
        assertEquals(pos, crawler.getPosition());

        Enemy sentry = factory.createEnemy("SentryEnemy", pos);
        assertInstanceOf(SentryEnemy.class, sentry);

        Enemy bomber = factory.createEnemy("bomber", pos);
        assertInstanceOf(BomberEnemy.class, bomber);

        Enemy hunter = factory.createEnemy("HUNTER", pos);
        assertInstanceOf(HunterEnemy.class, hunter);

        Enemy warden = factory.createEnemy("WARDEN", pos);
        assertInstanceOf(WardenBossEnemy.class, warden);

        Enemy theWarden = factory.createEnemy("The Warden", pos);
        assertInstanceOf(WardenBossEnemy.class, theWarden);
    }

    @Test
    @DisplayName("Should create enemy with custom identifier")
    void testCreateEnemyWithCustomId() {
        Position pos = new Position(4, 5);
        Enemy enemy = factory.createEnemy("CRAWLER", "custom_crawler_99", pos);

        assertInstanceOf(CrawlerEnemy.class, enemy);
        assertEquals("custom_crawler_99", enemy.getId());
        assertEquals(pos, enemy.getPosition());
    }

    @Test
    @DisplayName("Should validate enemy types correctly")
    void testIsValidEnemyType() {
        assertTrue(EnemyFactory.isValidEnemyType("CRAWLER"));
        assertTrue(EnemyFactory.isValidEnemyType("crawlerenemy"));
        assertTrue(EnemyFactory.isValidEnemyType("Sentry"));
        assertTrue(EnemyFactory.isValidEnemyType("The Warden"));
        assertTrue(EnemyFactory.isValidEnemyType("BOMBER"));
        assertTrue(EnemyFactory.isValidEnemyType("hunter"));

        assertFalse(EnemyFactory.isValidEnemyType("ALIEN"));
        assertFalse(EnemyFactory.isValidEnemyType(null));
        assertFalse(EnemyFactory.isValidEnemyType(""));
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException on invalid or null parameters")
    void testInvalidParameters() {
        Position pos = new Position(1, 1);

        assertThrows(NullPointerException.class, () -> factory.createEnemy("CRAWLER", null));
        assertThrows(IllegalArgumentException.class, () -> factory.createEnemy(null, pos));
        assertThrows(IllegalArgumentException.class, () -> factory.createEnemy("ZOMBIE", pos));
    }

    @Test
    @DisplayName("Should return immutable available enemy types list")
    void testGetAvailableTypes() {
        List<String> types = EnemyFactory.getAvailableTypes();
        assertTrue(types.containsAll(List.of("CRAWLER", "SENTRY", "BOMBER", "HUNTER", "LEECH", "SPITTER", "TANK", "WARDEN")));
        assertEquals(8, types.size());
    }
}
