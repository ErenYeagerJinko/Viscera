package com.viscera.orm.repository;

import com.viscera.api.dto.LeaderboardEntryDto;
import com.viscera.exception.DatabaseException;
import com.viscera.orm.config.JpaTransactionManager;
import com.viscera.orm.entity.FloorStatEntity;
import com.viscera.orm.entity.GameRunEntity;
import com.viscera.orm.entity.PlayerEntity;
import com.viscera.orm.entity.PossessionEntity;
import com.viscera.orm.entity.RunRelicEntity;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Hibernate 6 ORM implementation of {@link GameRunRepository}.
 *
 * <p>Persists {@link GameRunEntity} and its cascaded {@link FloorStatEntity},
 * {@link PossessionEntity}, and {@link RunRelicEntity} collections atomically
 * via {@link JpaTransactionManager}, and provides HQL leaderboard/analytics queries.</p>
 */
public class HibernateGameRunRepository implements GameRunRepository {

    private final JpaTransactionManager txManager;

    public HibernateGameRunRepository() {
        this(new JpaTransactionManager());
    }

    public HibernateGameRunRepository(JpaTransactionManager txManager) {
        this.txManager = Objects.requireNonNull(txManager, "txManager must not be null");
    }

    @Override
    public void saveCompletedRun(GameRunEntity run,
                                 List<FloorStatEntity> floorStats,
                                 List<PossessionEntity> possessions,
                                 List<RunRelicEntity> relics) throws DatabaseException {
        Objects.requireNonNull(run, "run must not be null");
        txManager.executeInTransaction(session -> {
            if (run.getPlayer() != null && run.getPlayer().getPlayerId() != null) {
                PlayerEntity managedPlayer = session.getReference(PlayerEntity.class, run.getPlayer().getPlayerId());
                run.setPlayer(managedPlayer);
            }
            if (floorStats != null) {
                for (FloorStatEntity fs : floorStats) {
                    if (fs != null && !run.getFloorStats().contains(fs)) {
                        run.addFloorStat(fs);
                    } else if (fs != null) {
                        fs.setRun(run);
                    }
                }
            }
            if (possessions != null) {
                for (PossessionEntity p : possessions) {
                    if (p != null && !run.getPossessions().contains(p)) {
                        run.addPossession(p);
                    } else if (p != null) {
                        p.setRun(run);
                    }
                }
            }
            if (relics != null) {
                for (RunRelicEntity r : relics) {
                    if (r != null && !run.getRelics().contains(r)) {
                        run.addRelic(r);
                    } else if (r != null) {
                        r.setRun(run);
                    }
                }
            }
            session.persist(run);
        });
    }

    @Override
    public List<LeaderboardEntryDto> getTopScores(int limit) throws DatabaseException {
        int max = limit > 0 ? limit : 50;
        return txManager.executeInTransactionWithResult(session ->
                session.createQuery(
                                "SELECT new com.viscera.api.dto.LeaderboardEntryDto(" +
                                        "r.runId, COALESCE(p.username, 'Guest'), r.totalScore, " +
                                        "r.floorsCleared, r.totalLiesCaught, r.seed, r.isCompleted, r.createdAt) " +
                                        "FROM GameRunEntity r LEFT JOIN r.player p " +
                                        "WHERE r.isCompleted = true " +
                                        "ORDER BY r.totalScore DESC, r.floorsCleared DESC, r.createdAt ASC",
                                LeaderboardEntryDto.class)
                        .setMaxResults(max)
                        .getResultList());
    }

    @Override
    public List<LeaderboardEntryDto> getPlayerHistory(String playerId) throws DatabaseException {
        if (playerId == null) {
            return List.of();
        }
        return txManager.executeInTransactionWithResult(session ->
                session.createQuery(
                                "SELECT new com.viscera.api.dto.LeaderboardEntryDto(" +
                                        "r.runId, COALESCE(p.username, 'Guest'), r.totalScore, " +
                                        "r.floorsCleared, r.totalLiesCaught, r.seed, r.isCompleted, r.createdAt) " +
                                        "FROM GameRunEntity r LEFT JOIN r.player p " +
                                        "WHERE p.playerId = :playerId " +
                                        "ORDER BY r.createdAt DESC",
                                LeaderboardEntryDto.class)
                        .setParameter("playerId", playerId)
                        .getResultList());
    }

    @Override
    public Optional<GameRunEntity> findById(String runId) throws DatabaseException {
        if (runId == null) {
            return Optional.empty();
        }
        return txManager.executeInTransactionWithResult(session -> {
            List<GameRunEntity> matches = session.createQuery(
                            "SELECT r FROM GameRunEntity r LEFT JOIN FETCH r.player WHERE r.runId = :runId",
                            GameRunEntity.class)
                    .setParameter("runId", runId)
                    .getResultList();
            return matches.isEmpty() ? Optional.empty() : Optional.of(matches.get(0));
        });
    }

    @Override
    public Map<String, Object> getHostUsageStats() throws DatabaseException {
        return txManager.executeInTransactionWithResult(session -> {
            Long totalCount = session.createQuery("SELECT COUNT(p) FROM PossessionEntity p", Long.class)
                    .getSingleResult();
            int totalPossessionsAll = totalCount != null ? totalCount.intValue() : 0;

            List<Object[]> rows = session.createQuery(
                            "SELECT p.hostType, COUNT(p), AVG(p.turnsHeld), AVG(p.damageAbsorbed), " +
                                    "SUM(CASE WHEN p.ejected = true THEN 1 ELSE 0 END) " +
                                    "FROM PossessionEntity p GROUP BY p.hostType",
                            Object[].class)
                    .getResultList();

            Map<String, Object> stats = new LinkedHashMap<>();
            stats.put("totalPossessions", totalPossessionsAll);

            Map<String, Object> hostBreakdown = new LinkedHashMap<>();
            for (Object[] row : rows) {
                String hostType = (String) row[0];
                int count = ((Number) row[1]).intValue();
                double avgTurns = row[2] != null ? Math.round(((Number) row[2]).doubleValue() * 100.0) / 100.0 : 0.0;
                double avgDamage = row[3] != null ? Math.round(((Number) row[3]).doubleValue() * 100.0) / 100.0 : 0.0;
                int ejections = row[4] != null ? ((Number) row[4]).intValue() : 0;
                double pickRate = totalPossessionsAll > 0 ? (count * 100.0 / totalPossessionsAll) : 0.0;

                Map<String, Object> hostData = new LinkedHashMap<>();
                hostData.put("totalPossessions", count);
                hostData.put("avgTurnsHeld", avgTurns);
                hostData.put("avgDamageAbsorbed", avgDamage);
                hostData.put("totalEjections", ejections);
                hostData.put("pickRatePercentage", Math.round(pickRate * 10.0) / 10.0);

                hostBreakdown.put(hostType, hostData);
            }
            stats.put("hosts", hostBreakdown);
            return stats;
        });
    }
}
