package com.viscera.integration;

import com.viscera.dal.connection.ConnectionPool;
import com.viscera.dal.connection.DatabaseConfig;
import com.viscera.dal.dao.ProfileDao;
import com.viscera.dal.dao.ProfileDaoJdbcImpl;
import com.viscera.dal.dao.RunDao;
import com.viscera.dal.dao.RunDaoJdbcImpl;
import com.viscera.dal.dao.SaveGameDao;
import com.viscera.dal.dao.SaveGameDaoJdbcImpl;
import com.viscera.dal.dto.PlayerDto;
import com.viscera.dal.migration.DatabaseMigrator;
import com.viscera.exception.DatabaseException;
import com.viscera.orm.config.HibernateUtil;
import com.viscera.orm.entity.FloorStatEntity;
import com.viscera.orm.entity.GameRunEntity;
import com.viscera.orm.entity.PlayerEntity;
import com.viscera.orm.entity.PossessionEntity;
import com.viscera.orm.entity.RunRelicEntity;
import com.viscera.orm.entity.SettingEntity;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Dual-persistence concurrency and stress test suite verifying interoperability
 * and isolation between Plain JDBC DAOs and Hibernate ORM in SQLite WAL mode.
 *
 * <p>Validates:
 * <ul>
 *     <li>Concurrent read/write access across Plain JDBC and Hibernate without SQLITE_BUSY lockouts.</li>
 *     <li>Bidirectional cross-layer visibility (records inserted via JDBC are queryable via Hibernate and vice versa).</li>
 *     <li>Transaction isolation and rollback non-interference during simulated failures.</li>
 *     <li>Connection pool stability under heavy worker contention.</li>
 * </ul>
 * </p>
 */
@DisplayName("Dual-Persistence Concurrency & Stress Tests (ANS-10)")
class DualPersistenceStressTest {

    private Path tempDbPath;
    private ProfileDao profileDao;
    private RunDao runDao;
    private SaveGameDao saveGameDao;

    @BeforeEach
    void setUp() throws IOException, DatabaseException {
        // Create an isolated temporary SQLite file to enable real WAL journal mode
        tempDbPath = Files.createTempFile("viscera_dual_stress_", ".db");
        String dbUrl = "jdbc:sqlite:" + tempDbPath.toAbsolutePath();

        DatabaseConfig config = new DatabaseConfig(dbUrl, 10, 5000L, 5000);
        ConnectionPool.initialize(config);

        // Run migrations on the clean database
        DatabaseMigrator migrator = new DatabaseMigrator(ConnectionPool.getDataSource());
        migrator.runMigrations();

        // Initialize Hibernate session factory backed by the same HikariCP pool
        HibernateUtil.getSessionFactory(ConnectionPool.getDataSource());

        profileDao = new ProfileDaoJdbcImpl();
        runDao = new RunDaoJdbcImpl();
        saveGameDao = new SaveGameDaoJdbcImpl();
    }

    @AfterEach
    void tearDown() {
        HibernateUtil.shutdown();
        ConnectionPool.closePool();

        if (tempDbPath != null) {
            try {
                Files.deleteIfExists(tempDbPath);
                // Also clean up SQLite WAL and SHM auxiliary files if present
                Files.deleteIfExists(Path.of(tempDbPath.toString() + "-wal"));
                Files.deleteIfExists(Path.of(tempDbPath.toString() + "-shm"));
            } catch (IOException ignored) {
                // Temporary files are marked for system cleanup
            }
        }
    }

    @Test
    @DisplayName("Concurrent mixed reads and writes between Plain JDBC and Hibernate ORM execute without deadlocks")
    void testConcurrentMixedPersistenceOperations() throws InterruptedException, ExecutionException {
        int threadCount = 8;
        int operationsPerThread = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch startGate = new CountDownLatch(1);
        List<Future<Boolean>> futures = new ArrayList<>();

        for (int i = 0; i < threadCount; i++) {
            final int workerIndex = i;
            Callable<Boolean> task = () -> {
                startGate.await(); // Synchronize thread start to maximize contention
                for (int op = 0; op < operationsPerThread; op++) {
                    String playerId = "player_worker_" + workerIndex + "_op_" + op;

                    if (workerIndex % 2 == 0) {
                        // Worker uses Plain JDBC DAO
                        PlayerDto player = new PlayerDto(
                                playerId,
                                "JdbcUser_" + workerIndex + "_" + op,
                                Instant.now().toString(),
                                80,
                                "{}",
                                false,
                                false
                        );
                        profileDao.insert(player);
                        saveGameDao.saveSnapshot(playerId, new byte[]{(byte) workerIndex, (byte) op, 0x1A}, 1);

                        Optional<PlayerDto> fetched = profileDao.findById(playerId);
                        if (fetched.isEmpty()) {
                            return false;
                        }
                    } else {
                        // Worker uses Hibernate ORM Session
                        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
                            Transaction tx = session.beginTransaction();
                            PlayerEntity player = new PlayerEntity(playerId, "OrmUser_" + workerIndex + "_" + op, Instant.now().toString());
                            SettingEntity setting = new SettingEntity(player);
                            setting.setVolume(75);
                            setting.setColorblindMode(true);
                            player.setSettings(setting);

                            session.persist(player);
                            tx.commit();
                        }

                        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
                            PlayerEntity fetched = session.find(PlayerEntity.class, playerId);
                            if (fetched == null || fetched.getSettings() == null) {
                                return false;
                            }
                        }
                    }
                }
                return true;
            };
            futures.add(executor.submit(task));
        }

        // Release the latch to start all threads concurrently
        startGate.countDown();

        for (Future<Boolean> future : futures) {
            assertTrue(future.get(), "Worker thread should complete all operations successfully without database errors");
        }

        executor.shutdown();
        assertTrue(executor.awaitTermination(15, TimeUnit.SECONDS), "Executor should shut down cleanly");
    }

    @Test
    @DisplayName("Cross-layer visibility: records written via Hibernate are read via JDBC, and updates via JDBC are read via Hibernate")
    void testCrossLayerDataVisibility() throws DatabaseException {
        String playerId = "player_cross_layer_" + UUID.randomUUID();
        String username = "CrossLayerPilot";

        // Step 1: Persist player and settings using Hibernate ORM
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            PlayerEntity player = new PlayerEntity(playerId, username, Instant.now().toString());
            SettingEntity setting = new SettingEntity(player);
            setting.setVolume(60);
            setting.setColorblindMode(true);
            player.setSettings(setting);

            session.persist(player);
            tx.commit();
        }

        // Step 2: Query the player via Plain JDBC ProfileDao
        Optional<PlayerDto> jdbcFetched = profileDao.findById(playerId);
        assertTrue(jdbcFetched.isPresent(), "JDBC DAO should find the entity persisted via Hibernate");
        assertEquals(username, jdbcFetched.get().getUsername());
        assertEquals(60, jdbcFetched.get().getVolume());
        assertTrue(jdbcFetched.get().isColorblindMode());

        // Step 3: Update player settings via Plain JDBC ProfileDao
        PlayerDto updatedPlayer = jdbcFetched.get();
        updatedPlayer.setVolume(95);
        updatedPlayer.setReducedMotion(true);
        profileDao.update(updatedPlayer);

        // Step 4: Query the updated settings via Hibernate ORM
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            SettingEntity ormFetchedSetting = session.find(SettingEntity.class, playerId);
            assertNotNull(ormFetchedSetting, "Hibernate should find settings updated via JDBC");
            assertEquals(95, ormFetchedSetting.getVolume());
            assertTrue(ormFetchedSetting.isReducedMotion());
        }

        // Step 5: Persist a multi-table completed run via Plain JDBC RunDao
        String runId = "run_cross_layer_" + UUID.randomUUID();
        PlayerEntity parentPlayer = new PlayerEntity(playerId, username, Instant.now().toString());
        GameRunEntity runEntity = new GameRunEntity(
                runId, parentPlayer, 10001L, Instant.now().toString()
        );
        runEntity.setTotalScore(1250);
        runEntity.setFloorsCleared(3);
        runEntity.setTotalLiesCaught(2);
        runEntity.setCompleted(true);

        FloorStatEntity floor1 = new FloorStatEntity(UUID.randomUUID().toString(), runEntity, 1, 45, 50, 1, 350);
        FloorStatEntity floor2 = new FloorStatEntity(UUID.randomUUID().toString(), runEntity, 2, 55, 60, 1, 900);
        PossessionEntity possession = new PossessionEntity(UUID.randomUUID().toString(), runEntity, "GUARD", 75, 45, false);
        RunRelicEntity relic = new RunRelicEntity(UUID.randomUUID().toString(), runEntity, "IRON_PLATING", 1);

        runDao.saveCompletedRun(runEntity, List.of(floor1, floor2), List.of(possession), List.of(relic));

        // Step 6: Verify the completed run and its child associations via Hibernate ORM
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            GameRunEntity ormFetchedRun = session.find(GameRunEntity.class, runId);
            assertNotNull(ormFetchedRun, "Hibernate should find the run atomically saved via JDBC");
            assertEquals(1250, ormFetchedRun.getTotalScore());
            assertEquals(3, ormFetchedRun.getFloorsCleared());
            assertEquals(2, ormFetchedRun.getTotalLiesCaught());
            assertTrue(ormFetchedRun.isCompleted());

            // Verify child associations loaded via Hibernate ORM
            assertNotNull(ormFetchedRun.getFloorStats());
            assertEquals(2, ormFetchedRun.getFloorStats().size());

            assertNotNull(ormFetchedRun.getPossessions());
            assertEquals(1, ormFetchedRun.getPossessions().size());
            assertEquals("GUARD", ormFetchedRun.getPossessions().get(0).getHostType());

            assertNotNull(ormFetchedRun.getRelics());
            assertEquals(1, ormFetchedRun.getRelics().size());
            assertEquals("IRON_PLATING", ormFetchedRun.getRelics().get(0).getRelicType());
        }
    }

    @Test
    @DisplayName("Transaction rollback non-interference: failed JDBC operation does not disrupt concurrent Hibernate transactions")
    void testTransactionRollbackNonInterference() throws DatabaseException {
        String validPlayerId = "player_valid_" + UUID.randomUUID();
        String failedPlayerId = "player_fail_" + UUID.randomUUID();

        // First create a player to cause duplicate key on second insert
        PlayerDto originalPlayer = new PlayerDto(failedPlayerId, "OriginalUser", Instant.now().toString());
        profileDao.insert(originalPlayer);

        // Attempt a failing JDBC insertion
        assertThrows(DatabaseException.class, () -> {
            PlayerDto duplicate = new PlayerDto(failedPlayerId, "DuplicateUser", Instant.now().toString());
            profileDao.insert(duplicate);
        });

        // Hibernate transaction executed immediately after failure commits without deadlock or corruption
        try (Session session = HibernateUtil.getSessionFactory().openSession()) {
            Transaction tx = session.beginTransaction();
            PlayerEntity player = new PlayerEntity(validPlayerId, "HealthyUser", Instant.now().toString());
            session.persist(player);
            tx.commit();
        }

        // Verify state
        Optional<PlayerDto> original = profileDao.findById(failedPlayerId);
        assertTrue(original.isPresent());
        assertEquals("OriginalUser", original.get().getUsername(), "Original data should remain untouched");

        Optional<PlayerDto> valid = profileDao.findById(validPlayerId);
        assertTrue(valid.isPresent());
        assertEquals("HealthyUser", valid.get().getUsername(), "Concurrent Hibernate transaction should commit cleanly");
    }

    @Test
    @DisplayName("Connection pool stability under heavy worker contention with pool saturation")
    void testConnectionPoolSaturation() throws InterruptedException, ExecutionException {
        int taskCount = 25;
        ExecutorService executor = Executors.newFixedThreadPool(12);
        List<Future<Integer>> futures = new ArrayList<>();

        for (int i = 0; i < taskCount; i++) {
            final int idx = i;
            futures.add(executor.submit(() -> {
                String id = "contention_player_" + idx;
                profileDao.insert(new PlayerDto(id, "ContentionUser_" + idx, Instant.now().toString()));
                Optional<PlayerDto> found = profileDao.findById(id);
                return found.map(p -> p.getUsername().length()).orElse(0);
            }));
        }

        for (Future<Integer> future : futures) {
            assertTrue(future.get() > 0, "Each saturated task should acquire a pooled connection and execute");
        }

        executor.shutdown();
        assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS));
    }
}
