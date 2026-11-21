package com.viscera.orm;

import com.viscera.dal.connection.ConnectionPool;
import com.viscera.dal.connection.DatabaseConfig;
import com.viscera.dal.migration.DatabaseMigrator;
import com.viscera.exception.DatabaseException;
import com.viscera.orm.config.HibernateUtil;
import com.viscera.orm.config.JpaTransactionManager;
import com.viscera.orm.entity.PlayerEntity;
import org.hibernate.Session;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("JPA Transaction Manager Tests (ANS-04)")
class JpaTransactionManagerTest {

    private JpaTransactionManager txManager;

    @BeforeEach
    void setUp() throws DatabaseException {
        ConnectionPool.initialize(DatabaseConfig.inMemory());
        DatabaseMigrator migrator = new DatabaseMigrator(ConnectionPool.getDataSource());
        migrator.runMigrations();
        HibernateUtil.getSessionFactory(ConnectionPool.getDataSource());
        txManager = new JpaTransactionManager();
    }

    @AfterEach
    void tearDown() {
        HibernateUtil.shutdown();
        ConnectionPool.closePool();
    }

    @Test
    @DisplayName("Transaction commits successfully when action completes normally")
    void testExecuteInTransactionCommit() throws DatabaseException {
        String playerId = UUID.randomUUID().toString();
        String username = "TxUser_" + System.currentTimeMillis();

        txManager.executeInTransaction(session -> {
            PlayerEntity player = new PlayerEntity(playerId, username, Instant.now().toString());
            session.persist(player);
        });

        try (Session session = HibernateUtil.openSession()) {
            PlayerEntity fetched = session.get(PlayerEntity.class, playerId);
            assertNotNull(fetched);
            assertEquals(username, fetched.getUsername());
        }

        // Also verify executeInTransactionWithResult
        PlayerEntity retrieved = txManager.executeInTransactionWithResult(session -> session.get(PlayerEntity.class, playerId));
        assertNotNull(retrieved);
        assertEquals(username, retrieved.getUsername());
    }

    @Test
    @DisplayName("Transaction automatically rolls back when an exception occurs")
    void testExecuteInTransactionRollback() throws DatabaseException {
        String playerId = UUID.randomUUID().toString();

        assertThrows(DatabaseException.class, () -> {
            txManager.executeInTransaction(session -> {
                PlayerEntity player = new PlayerEntity(playerId, "WillRollback", Instant.now().toString());
                session.persist(player);
                throw new RuntimeException("Simulated mid-transaction failure");
            });
        });

        try (Session session = HibernateUtil.openSession()) {
            PlayerEntity fetched = session.get(PlayerEntity.class, playerId);
            assertNull(fetched, "Player entity must not exist after transaction rollback");
        }
    }

    @Test
    @DisplayName("Dual persistence bridge: executeWorkInTransaction executes raw JDBC on shared connection")
    void testExecuteWorkInTransactionBridge() throws DatabaseException {
        String playerId = UUID.randomUUID().toString();
        String username = "JdbcBridgeUser_" + System.currentTimeMillis();
        String timestamp = Instant.now().toString();

        // 1. Insert via raw JDBC Work delegate inside transaction
        txManager.executeWorkInTransaction(conn -> {
            String sql = "INSERT INTO player (player_id, username, created_at) VALUES (?, ?, ?);";
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, playerId);
                pstmt.setString(2, username);
                pstmt.setString(3, timestamp);
                pstmt.executeUpdate();
            }
        });

        // 2. Query back via Hibernate entity session
        try (Session session = HibernateUtil.openSession()) {
            PlayerEntity fetched = session.get(PlayerEntity.class, playerId);
            assertNotNull(fetched, "Entity inserted via JDBC Work must be visible to Hibernate session");
            assertEquals(username, fetched.getUsername());
        }

        // 3. Query back via raw JDBC Work delegate
        String[] fetchedUsername = new String[1];
        txManager.executeWorkInTransaction(conn -> {
            String sql = "SELECT username FROM player WHERE player_id = ?;";
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, playerId);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        fetchedUsername[0] = rs.getString(1);
                    }
                }
            }
        });

        assertEquals(username, fetchedUsername[0]);
    }
}
