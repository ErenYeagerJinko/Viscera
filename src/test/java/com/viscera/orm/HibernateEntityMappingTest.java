package com.viscera.orm;

import com.viscera.dal.connection.ConnectionPool;
import com.viscera.dal.connection.DatabaseConfig;
import com.viscera.dal.migration.DatabaseMigrator;
import com.viscera.exception.DatabaseException;
import com.viscera.orm.config.HibernateUtil;
import com.viscera.orm.entity.AdminAccountEntity;
import com.viscera.orm.entity.ContentDefinitionEntity;
import com.viscera.orm.entity.FloorStatEntity;
import com.viscera.orm.entity.GameRunEntity;
import com.viscera.orm.entity.PlayerEntity;
import com.viscera.orm.entity.PossessionEntity;
import com.viscera.orm.entity.RunRelicEntity;
import com.viscera.orm.entity.SaveGameEntity;
import com.viscera.orm.entity.SettingEntity;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Hibernate JPA Entity Mapping Tests (ANS-04)")
class HibernateEntityMappingTest {

    @BeforeEach
    void setUp() throws DatabaseException {
        ConnectionPool.initialize(DatabaseConfig.inMemory());
        DatabaseMigrator migrator = new DatabaseMigrator(ConnectionPool.getDataSource());
        migrator.runMigrations();
        HibernateUtil.getSessionFactory(ConnectionPool.getDataSource());
    }

    @AfterEach
    void tearDown() {
        HibernateUtil.shutdown();
        ConnectionPool.closePool();
    }

    @Test
    @DisplayName("Persist player with cascade setting and verify bidirectional mapping")
    void testPlayerAndSettingCascade() throws DatabaseException {
        String playerId = UUID.randomUUID().toString();
        String username = "ParasiteHunter_" + System.currentTimeMillis();
        String timestamp = Instant.now().toString();

        PlayerEntity player = new PlayerEntity(playerId, username, timestamp);
        SettingEntity setting = new SettingEntity(playerId, 75, "{\"KEY_UP\":\"W\"}", true, false);
        player.setSettings(setting);

        try (Session session = HibernateUtil.openSession()) {
            Transaction tx = session.beginTransaction();
            session.persist(player);
            tx.commit();
        }

        try (Session session = HibernateUtil.openSession()) {
            PlayerEntity fetched = session.get(PlayerEntity.class, playerId);
            assertNotNull(fetched);
            assertEquals(username, fetched.getUsername());
            assertNotNull(fetched.getSettings());
            assertEquals(75, fetched.getSettings().getVolume());
            assertTrue(fetched.getSettings().isColorblindMode());
            assertFalse(fetched.getSettings().isReducedMotion());
        }

        // Test cascade deletion
        try (Session session = HibernateUtil.openSession()) {
            Transaction tx = session.beginTransaction();
            PlayerEntity toDelete = session.get(PlayerEntity.class, playerId);
            session.remove(toDelete);
            tx.commit();
        }

        try (Session session = HibernateUtil.openSession()) {
            assertNull(session.get(PlayerEntity.class, playerId));
            assertNull(session.get(SettingEntity.class, playerId));
        }
    }

    @Test
    @DisplayName("Persist GameRun with FloorStats, Possessions, and Relics cascade")
    void testGameRunWithChildCollections() throws DatabaseException {
        String playerId = UUID.randomUUID().toString();
        String runId = UUID.randomUUID().toString();
        String timestamp = Instant.now().toString();

        PlayerEntity player = new PlayerEntity(playerId, "Speedrunner_" + System.currentTimeMillis(), timestamp);
        GameRunEntity run = new GameRunEntity(runId, player, 133742L, timestamp);
        run.setTotalScore(1250);
        run.setFloorsCleared(3);
        run.setTotalLiesCaught(5);
        run.setCompleted(true);

        FloorStatEntity floor1 = new FloorStatEntity(UUID.randomUUID().toString(), run, 1, 14, 12, 1, 400);
        FloorStatEntity floor2 = new FloorStatEntity(UUID.randomUUID().toString(), run, 2, 18, 15, 2, 450);
        run.addFloorStat(floor1);
        run.addFloorStat(floor2);

        PossessionEntity possession = new PossessionEntity(UUID.randomUUID().toString(), run, "GUARD", 8, 30, false);
        run.addPossession(possession);

        RunRelicEntity relic = new RunRelicEntity(UUID.randomUUID().toString(), run, "IRON_PLATING", 1);
        run.addRelic(relic);

        player.addRun(run);

        try (Session session = HibernateUtil.openSession()) {
            Transaction tx = session.beginTransaction();
            session.persist(player);
            session.persist(run);
            tx.commit();
        }

        try (Session session = HibernateUtil.openSession()) {
            GameRunEntity fetchedRun = session.get(GameRunEntity.class, runId);
            assertNotNull(fetchedRun);
            assertEquals(1250, fetchedRun.getTotalScore());
            assertEquals(3, fetchedRun.getFloorsCleared());
            assertTrue(fetchedRun.isCompleted());
            assertEquals(2, fetchedRun.getFloorStats().size());
            assertEquals(1, fetchedRun.getPossessions().size());
            assertEquals(1, fetchedRun.getRelics().size());
            assertEquals("GUARD", fetchedRun.getPossessions().get(0).getHostType());
            assertEquals("IRON_PLATING", fetchedRun.getRelics().get(0).getRelicType());
        }
    }

    @Test
    @DisplayName("Persist and retrieve binary SaveGame snapshot")
    void testSaveGamePersistence() throws DatabaseException {
        String saveId = UUID.randomUUID().toString();
        String playerId = UUID.randomUUID().toString();
        byte[] snapshotData = new byte[]{0x12, 0x34, 0x56, 0x78, (byte) 0x9A, (byte) 0xBC, (byte) 0xDE, (byte) 0xF0};

        PlayerEntity player = new PlayerEntity(playerId, "SaveUser_" + System.currentTimeMillis(), Instant.now().toString());
        SaveGameEntity saveGame = new SaveGameEntity(saveId, playerId, snapshotData, 1, Instant.now().toString());

        try (Session session = HibernateUtil.openSession()) {
            Transaction tx = session.beginTransaction();
            session.persist(player);
            session.persist(saveGame);
            tx.commit();
        }

        try (Session session = HibernateUtil.openSession()) {
            SaveGameEntity fetched = session.get(SaveGameEntity.class, saveId);
            assertNotNull(fetched);
            assertEquals(playerId, fetched.getPlayerId());
            assertEquals(1, fetched.getGeneratorVersion());
            assertArrayEquals(snapshotData, fetched.getSnapshotBytes());
        }
    }

    @Test
    @DisplayName("Query seeded ContentDefinition rows via HQL")
    void testContentDefinitionQuerying() throws DatabaseException {
        try (Session session = HibernateUtil.openSession()) {
            ContentDefinitionEntity guard = session.createQuery(
                    "FROM ContentDefinitionEntity WHERE name = :name", ContentDefinitionEntity.class)
                    .setParameter("name", "GUARD")
                    .uniqueResult();

            assertNotNull(guard);
            assertEquals("HOST", guard.getEntityType());
            assertEquals(30, guard.getBaseHp());
            assertEquals(5, guard.getCooldown());

            Long hostCount = session.createQuery(
                    "SELECT count(c) FROM ContentDefinitionEntity c WHERE c.entityType = 'HOST'", Long.class)
                    .uniqueResult();
            assertEquals(4L, hostCount);
        }
    }

    @Test
    @DisplayName("Persist and query AdminAccount credentials")
    void testAdminAccountPersistence() throws DatabaseException {
        String adminId = UUID.randomUUID().toString();
        AdminAccountEntity admin = new AdminAccountEntity(
                adminId,
                "moderator_1",
                "hashed_pw_abc123",
                "salt_xyz789",
                Instant.now().toString()
        );

        try (Session session = HibernateUtil.openSession()) {
            Transaction tx = session.beginTransaction();
            session.persist(admin);
            tx.commit();
        }

        try (Session session = HibernateUtil.openSession()) {
            AdminAccountEntity fetched = session.createQuery(
                    "FROM AdminAccountEntity WHERE username = :username", AdminAccountEntity.class)
                    .setParameter("username", "moderator_1")
                    .uniqueResult();

            assertNotNull(fetched);
            assertEquals("hashed_pw_abc123", fetched.getPasswordHash());
            assertEquals("salt_xyz789", fetched.getSalt());
        }
    }
}
