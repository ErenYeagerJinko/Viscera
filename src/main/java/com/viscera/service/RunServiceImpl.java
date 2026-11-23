package com.viscera.service;

import com.viscera.api.dto.CommandRequest;
import com.viscera.api.dto.CreateRunRequest;
import com.viscera.api.dto.EntityDto;
import com.viscera.api.dto.FloorDto;
import com.viscera.api.dto.RunResponse;
import com.viscera.api.dto.TileDto;
import com.viscera.dal.dao.ProfileDao;
import com.viscera.dal.dao.ProfileDaoJdbcImpl;
import com.viscera.dal.dao.RunDao;
import com.viscera.dal.dao.RunDaoJdbcImpl;
import com.viscera.dal.dao.SaveGameDao;
import com.viscera.dal.dao.SaveGameDaoJdbcImpl;
import com.viscera.dal.dto.PlayerDto;
import com.viscera.engine.belief.BeliefBuilder;
import com.viscera.engine.belief.BeliefMap;
import com.viscera.engine.belief.BeliefTile;
import com.viscera.engine.generation.FloorGenerator;
import com.viscera.engine.generation.SeededRandom;
import com.viscera.engine.model.BatHost;
import com.viscera.engine.model.Direction;
import com.viscera.engine.model.Entity;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.GuardHost;
import com.viscera.engine.model.Host;
import com.viscera.engine.model.MedicHost;
import com.viscera.engine.model.Parasite;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.RunState;
import com.viscera.engine.model.ScoutHost;
import com.viscera.engine.turn.TurnEngine;
import com.viscera.engine.turn.TurnResult;
import com.viscera.exception.DatabaseException;
import com.viscera.exception.RunNotFoundException;
import com.viscera.exception.ValidationException;
import com.viscera.orm.entity.FloorStatEntity;
import com.viscera.orm.entity.GameRunEntity;
import com.viscera.orm.entity.PlayerEntity;
import com.viscera.orm.entity.PossessionEntity;
import com.viscera.orm.entity.RunRelicEntity;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Standard implementation of {@link RunService} orchestrating live roguelike turn simulations,
 * in-memory session lifecycles, and atomic multi-table completed run persistence
 * per GDD §8.6 and plan.md §2.4.1.
 */
public class RunServiceImpl implements RunService {

    private final ProfileDao profileDao;
    private final RunDao runDao;
    private final SaveGameDao saveGameDao;

    private final Map<String, ActiveRunSession> activeRuns = new ConcurrentHashMap<>();

    /**
     * Default constructor with production JDBC DAOs.
     */
    public RunServiceImpl() {
        this(new ProfileDaoJdbcImpl(), new RunDaoJdbcImpl(), new SaveGameDaoJdbcImpl());
    }

    /**
     * Dependency injection constructor for testing with mock or alternate DAOs.
     *
     * @param profileDao  DAO for player profile lookups
     * @param runDao      DAO for atomic run persistence
     * @param saveGameDao DAO for snapshot slot management
     */
    public RunServiceImpl(ProfileDao profileDao, RunDao runDao, SaveGameDao saveGameDao) {
        this.profileDao = Objects.requireNonNull(profileDao, "profileDao must not be null");
        this.runDao = Objects.requireNonNull(runDao, "runDao must not be null");
        this.saveGameDao = Objects.requireNonNull(saveGameDao, "saveGameDao must not be null");
    }

    @Override
    public RunResponse startNewRun(CreateRunRequest req) throws ValidationException, DatabaseException {
        if (req == null) {
            throw new ValidationException("CreateRunRequest cannot be null");
        }
        if (req.getPlayerId() == null || req.getPlayerId().trim().isEmpty()) {
            throw new ValidationException("Player ID cannot be null or empty");
        }

        String playerId = req.getPlayerId().trim();
        String username = "GuestRunner";

        if (!req.isGuest()) {
            Optional<PlayerDto> playerOpt = profileDao.findById(playerId);
            if (playerOpt.isEmpty()) {
                throw new ValidationException("Player profile not found for id: " + playerId);
            }
            username = playerOpt.get().getUsername();
        }

        long seed = (req.getSeed() != 0L) ? req.getSeed() : System.currentTimeMillis();
        String runId = UUID.randomUUID().toString();

        FloorGenerator floorGenerator = new FloorGenerator(seed);
        Floor floor = floorGenerator.generateFloor(1);

        Position startPos = (floor.getStartPosition() != null)
                ? floor.getStartPosition() : new Position(1, 1);

        String hostType = (req.getSelectedHostType() != null && !req.getSelectedHostType().trim().isEmpty())
                ? req.getSelectedHostType().trim().toUpperCase() : "GUARD";

        Parasite parasite = new Parasite("parasite_" + runId.substring(0, 8), startPos);
        Host host = createHostEntity(hostType, "host_" + runId.substring(0, 8), startPos);
        parasite.possess(host);

        SeededRandom beliefRandom = new SeededRandom(seed);
        BeliefBuilder beliefBuilder = new BeliefBuilder(beliefRandom);
        BeliefMap beliefMap = beliefBuilder.constructBeliefMap(floor, host);

        GameBoard board = new GameBoard(floor);
        board.addEntity(parasite);
        board.addEntity(host);

        RunState runState = new RunState(seed);
        TurnEngine turnEngine = new TurnEngine(board, runState);
        turnEngine.setBeliefMap(beliefMap);

        ActiveRunSession session = new ActiveRunSession(
                runId, playerId, username, seed, 1,
                floorGenerator, turnEngine, hostType, Instant.now()
        );
        session.getEventLog().add("Run initiated. Floor 1 generated from seed " + seed + ".");
        session.getEventLog().add("Possessed host " + hostType + " at position (" + startPos.getX() + ", " + startPos.getY() + ").");

        activeRuns.put(runId, session);

        return buildRunResponse(session, null);
    }

    @Override
    public RunResponse processCommand(String runId, CommandRequest req)
            throws RunNotFoundException, ValidationException, DatabaseException {
        validateRunId(runId);
        ActiveRunSession session = activeRuns.get(runId.trim());
        if (session == null) {
            throw new RunNotFoundException("Active run session not found for id: " + runId);
        }
        if (req == null) {
            throw new ValidationException("CommandRequest cannot be null");
        }
        if (req.getCommandType() == null || req.getCommandType().trim().isEmpty()) {
            throw new ValidationException("Command type cannot be null or empty");
        }

        TurnEngine engine = session.getTurnEngine();
        String cmdType = req.getCommandType().trim().toUpperCase();
        TurnResult turnResult;

        switch (cmdType) {
            case "MOVE" -> {
                if (req.getDirection() == null || req.getDirection().trim().isEmpty()) {
                    throw new ValidationException("Direction is required for MOVE command");
                }
                Direction dir = parseDirection(req.getDirection().trim());
                turnResult = engine.executeMove(dir);
            }
            case "SKIP", "WAIT" -> turnResult = engine.executeWait();
            case "EJECT" -> {
                Parasite activeParasite = engine.getActiveParasite();
                if (activeParasite != null && !activeParasite.isHostless()) {
                    activeParasite.eject();
                    turnResult = engine.executeWait();
                } else {
                    turnResult = engine.executeWait();
                }
            }
            default -> turnResult = engine.executeWait();
        }

        if (turnResult.getMessage() != null && !turnResult.getMessage().trim().isEmpty()) {
            session.getEventLog().add(turnResult.getMessage());
        }

        if (turnResult.isFloorCompleted()) {
            recordFloorCompletion(session);
        }

        return buildRunResponse(session, turnResult);
    }

    @Override
    public void endRun(String runId, boolean completed)
            throws RunNotFoundException, ValidationException, DatabaseException {
        validateRunId(runId);
        ActiveRunSession session = activeRuns.remove(runId.trim());
        if (session == null) {
            throw new RunNotFoundException("Active run session not found for id: " + runId);
        }

        PlayerEntity playerEntity = new PlayerEntity(session.getPlayerId(), session.getUsername(), session.getStartTime().toString());
        GameRunEntity runEntity = new GameRunEntity(
                session.getRunId(),
                playerEntity,
                session.getSeed(),
                session.getStartTime().toString()
        );

        RunState runState = session.getTurnEngine().getRunState();
        int finalScore = runState.getTotalScore();
        int floorsCleared = Math.max(0, session.getFloorNumber() - (completed ? 0 : 1));
        int liesCaught = runState.getTotalLiesCaught();

        runEntity.setTotalScore(finalScore);
        runEntity.setFloorsCleared(floorsCleared);
        runEntity.setTotalLiesCaught(liesCaught);
        runEntity.setCompleted(completed);

        // Record final host possession if active
        if (session.getCurrentHostType() != null) {
            PossessionEntity possession = new PossessionEntity(
                    UUID.randomUUID().toString(),
                    runEntity,
                    session.getCurrentHostType(),
                    session.getHostTurnsHeld(),
                    session.getHostDamageAbsorbed(),
                    false
            );
            session.getPossessions().add(possession);
        }

        // Atomically persist run across 4 tables (game_run, floor_stat, possession, run_relic)
        runDao.saveCompletedRun(
                runEntity,
                session.getFloorStats(),
                session.getPossessions(),
                session.getRelics()
        );

        // Delete active save slot
        saveGameDao.deleteSnapshot(session.getPlayerId());
    }

    @Override
    public RunResponse getRunState(String runId) throws RunNotFoundException, ValidationException {
        validateRunId(runId);
        ActiveRunSession session = activeRuns.get(runId.trim());
        if (session == null) {
            throw new RunNotFoundException("Active run session not found for id: " + runId);
        }
        return buildRunResponse(session, null);
    }

    @Override
    public boolean hasActiveRun(String runId) {
        if (runId == null || runId.trim().isEmpty()) {
            return false;
        }
        return activeRuns.containsKey(runId.trim());
    }

    private void recordFloorCompletion(ActiveRunSession session) {
        RunState state = session.getTurnEngine().getRunState();
        Floor currentFloor = session.getTurnEngine().getBoard().getCurrentFloor();

        PlayerEntity playerEntity = new PlayerEntity(session.getPlayerId(), session.getUsername(), session.getStartTime().toString());
        GameRunEntity runEntity = new GameRunEntity(session.getRunId(), playerEntity, session.getSeed(), session.getStartTime().toString());

        FloorStatEntity stat = new FloorStatEntity(
                UUID.randomUUID().toString(),
                runEntity,
                session.getFloorNumber(),
                state.getFloorTurnCount(),
                currentFloor.getParTurns(),
                state.getFloorLiesCaught(),
                state.getTotalScore()
        );
        session.getFloorStats().add(stat);

        // Generate next floor
        int nextFloorNumber = session.getFloorNumber() + 1;
        session.setFloorNumber(nextFloorNumber);
        Floor nextFloor = session.getFloorGenerator().generateFloor(nextFloorNumber);

        Position nextStart = (nextFloor.getStartPosition() != null)
                ? nextFloor.getStartPosition() : new Position(1, 1);

        session.getTurnEngine().getBoard().setCurrentFloor(nextFloor);

        Parasite parasite = session.getTurnEngine().getActiveParasite();
        if (parasite != null) {
            parasite.setPosition(nextStart);
            if (!parasite.isHostless() && parasite.getCurrentHost() != null) {
                parasite.getCurrentHost().setPosition(nextStart);
            }
        }

        session.getEventLog().add("Descended to Floor " + nextFloorNumber + ".");
    }

    private RunResponse buildRunResponse(ActiveRunSession session, TurnResult turnResult) {
        TurnEngine engine = session.getTurnEngine();
        RunState runState = engine.getRunState();
        Floor floor = engine.getBoard().getCurrentFloor();
        BeliefMap beliefMap = engine.getBeliefMap();

        List<TileDto> tileDtos = new ArrayList<>();
        int width = floor.getWidth();
        int height = floor.getHeight();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Position pos = new Position(x, y);
                BeliefTile bTile = (beliefMap != null) ? beliefMap.getBelief(pos) : null;
                if (bTile != null) {
                    tileDtos.add(new TileDto(
                            x, y,
                            bTile.getBelievedType().name(),
                            bTile.isLie() && !bTile.isVerified(),
                            bTile.isVerified()
                    ));
                } else if (floor.inBounds(pos)) {
                    tileDtos.add(new TileDto(
                            x, y,
                            floor.getTile(pos).getActualType().name(),
                            false,
                            true
                    ));
                }
            }
        }

        FloorDto floorDto = new FloorDto(width, height, tileDtos);

        List<EntityDto> entityDtos = new ArrayList<>();
        for (Entity e : engine.getBoard().getEntities()) {
            if (e.isAlive()) {
                entityDtos.add(new EntityDto(
                        e.getId(),
                        e.getName(),
                        e.getPosition().getX(),
                        e.getPosition().getY(),
                        e.getCurrentHp(),
                        e.getMaxHp()
                ));
            }
        }

        boolean isFloorComplete = (turnResult != null && turnResult.isFloorCompleted()) || runState.isVictory();
        boolean isGameOver = (turnResult != null && turnResult.isGameOver()) || runState.isGameOver();

        return new RunResponse(
                session.getRunId(),
                session.getFloorNumber(),
                runState.getCurrentSectionIndex(),
                0.0f,
                runState.getTrustScore(),
                runState.getTurnCount(),
                floorDto,
                entityDtos,
                new ArrayList<>(session.getEventLog()),
                isFloorComplete,
                isGameOver
        );
    }

    private Host createHostEntity(String hostType, String id, Position pos) {
        return switch (hostType) {
            case "SCOUT" -> new ScoutHost(id, pos);
            case "BAT" -> new BatHost(id, pos);
            case "MEDIC" -> new MedicHost(id, pos);
            default -> new GuardHost(id, pos);
        };
    }

    private Direction parseDirection(String dirStr) throws ValidationException {
        try {
            return Direction.valueOf(dirStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            return switch (dirStr.toUpperCase()) {
                case "NORTH", "W" -> Direction.UP;
                case "SOUTH", "S" -> Direction.DOWN;
                case "WEST", "A" -> Direction.LEFT;
                case "EAST", "D" -> Direction.RIGHT;
                default -> throw new ValidationException("Unrecognized direction: " + dirStr);
            };
        }
    }

    private void validateRunId(String runId) throws ValidationException {
        if (runId == null || runId.trim().isEmpty()) {
            throw new ValidationException("Run ID cannot be null or empty");
        }
    }

    // --- Inner Session Container ---

    private static class ActiveRunSession {
        private final String runId;
        private final String playerId;
        private final String username;
        private final long seed;
        private int floorNumber;
        private final FloorGenerator floorGenerator;
        private final TurnEngine turnEngine;
        private final String currentHostType;
        private final Instant startTime;

        private int hostTurnsHeld = 0;
        private int hostDamageAbsorbed = 0;

        private final List<String> eventLog = Collections.synchronizedList(new ArrayList<>());
        private final List<FloorStatEntity> floorStats = new ArrayList<>();
        private final List<PossessionEntity> possessions = new ArrayList<>();
        private final List<RunRelicEntity> relics = new ArrayList<>();

        public ActiveRunSession(String runId, String playerId, String username, long seed,
                                int floorNumber, FloorGenerator floorGenerator,
                                TurnEngine turnEngine, String currentHostType, Instant startTime) {
            this.runId = runId;
            this.playerId = playerId;
            this.username = username;
            this.seed = seed;
            this.floorNumber = floorNumber;
            this.floorGenerator = floorGenerator;
            this.turnEngine = turnEngine;
            this.currentHostType = currentHostType;
            this.startTime = startTime;
        }

        public String getRunId() { return runId; }
        public String getPlayerId() { return playerId; }
        public String getUsername() { return username; }
        public long getSeed() { return seed; }
        public int getFloorNumber() { return floorNumber; }
        public void setFloorNumber(int floorNumber) { this.floorNumber = floorNumber; }
        public FloorGenerator getFloorGenerator() { return floorGenerator; }
        public TurnEngine getTurnEngine() { return turnEngine; }
        public String getCurrentHostType() { return currentHostType; }
        public Instant getStartTime() { return startTime; }
        public int getHostTurnsHeld() { return hostTurnsHeld; }
        public int getHostDamageAbsorbed() { return hostDamageAbsorbed; }
        public List<String> getEventLog() { return eventLog; }
        public List<FloorStatEntity> getFloorStats() { return floorStats; }
        public List<PossessionEntity> getPossessions() { return possessions; }
        public List<RunRelicEntity> getRelics() { return relics; }
    }
}
