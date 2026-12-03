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
import com.viscera.engine.model.DiverHost;
import com.viscera.engine.model.Enemy;
import com.viscera.engine.model.EntityState;
import com.viscera.engine.model.GhostHost;
import com.viscera.engine.model.MinerHost;
import com.viscera.engine.model.Section;
import com.viscera.engine.model.Tile;
import com.viscera.engine.model.TileType;
import com.viscera.engine.pattern.command.EjectCommand;
import com.viscera.engine.pattern.command.RecallCommand;
import com.viscera.engine.pattern.command.UseAbilityCommand;
import com.viscera.engine.pattern.strategy.EchoAbility;
import com.viscera.engine.pattern.strategy.FlareAbility;
import com.viscera.exception.AbilityCooldownException;
import com.viscera.exception.LieThresholdNotMetException;
import com.viscera.engine.model.Entity;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.GuardHost;
import com.viscera.engine.model.Host;
import com.viscera.engine.model.MedicHost;
import com.viscera.engine.model.Parasite;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.RelicType;
import com.viscera.engine.model.RunState;
import com.viscera.engine.model.ScoutHost;
import com.viscera.engine.turn.TurnEngine;
import com.viscera.engine.turn.TurnResult;
import com.viscera.exception.DatabaseException;
import com.viscera.exception.ResourceNotFoundException;
import com.viscera.exception.RunNotFoundException;
import com.viscera.exception.SnapshotCorruptedException;
import com.viscera.exception.SnapshotException;
import com.viscera.snapshot.SnapshotSerializer;
import com.viscera.exception.ValidationException;
import com.viscera.orm.entity.FloorStatEntity;
import com.viscera.orm.entity.GameRunEntity;
import com.viscera.orm.entity.PlayerEntity;
import com.viscera.orm.entity.PossessionEntity;
import com.viscera.orm.entity.RunRelicEntity;

import java.io.Serializable;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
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
    private final SnapshotSerializer snapshots = new SnapshotSerializer();
    private static final int SAVED_LOG_LINES = 30;

    private final Map<String, ActiveRunSession> activeRuns = new ConcurrentHashMap<>();

    /** Seconds each section's preview lasts, by section index (GDD: 5, 4, 3, 2). */
    static final float[] PREVIEW_SECONDS = {5f, 4f, 3f, 2f};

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
        boolean guest = req.isGuest();
        String requestedId = req.getPlayerId() == null ? "" : req.getPlayerId().trim();
        if (!guest && requestedId.isEmpty()) {
            throw new ValidationException("Player ID cannot be null or empty");
        }

        String runId = UUID.randomUUID().toString();
        // guest runs (Quick Play) don't need a profile and are never saved (GDD)
        String playerId = guest ? "guest-" + runId.substring(0, 8) : requestedId;
        String username = "Guest";

        if (!guest) {
            Optional<PlayerDto> playerOpt = profileDao.findById(playerId);
            if (playerOpt.isEmpty()) {
                throw new ValidationException("Player profile not found for id: " + playerId);
            }
            username = playerOpt.get().getUsername();
        }

        long seed = (req.getSeed() != 0L) ? req.getSeed() : System.currentTimeMillis();

        FloorGenerator floorGenerator = new FloorGenerator(seed);
        Floor floor = floorGenerator.generateFloor(1);
        if (guest) {
            floor.setTheme("ruins");
        } else if (req.isSeedRun()) {
            String chosen = req.getSeedTheme();
            floor.setTheme(chosen != null && !chosen.isBlank() ? chosen : "monster_home");
        }

        Position startPos = (floor.getStartPosition() != null)
                ? floor.getStartPosition() : new Position(1, 1);

        String hostType = (req.getSelectedHostType() != null && !req.getSelectedHostType().trim().isEmpty())
                ? req.getSelectedHostType().trim().toUpperCase() : "GUARD";

        Parasite parasite = new Parasite("parasite_" + runId.substring(0, 8), startPos);
        Position hostPos = findAdjacentWalkableTile(floor, startPos);
        if (hostPos == null) {
            hostPos = new Position(startPos.getX() + 1, startPos.getY());
        }
        Host host = createHostEntity(hostType, "host_" + runId.substring(0, 8), hostPos);

        GameBoard board = new GameBoard(floor);
        board.addEntity(parasite);
        board.addEntity(host);
        floorGenerator.populateEntities(board);

        RunState runState = new RunState(seed);
        TurnEngine turnEngine = new TurnEngine(board, runState);
        // the starting host's own memory of the floor (GDD D.3); each host gets its own
        turnEngine.beginFloor(host);

        ActiveRunSession session = new ActiveRunSession(
                runId, playerId, username, seed, 1,
                floorGenerator, turnEngine, hostType, Instant.now()
        );
        session.getEventLog().add("Run initiated. Floor 1 generated from seed " + seed + ".");
        session.getEventLog().add("Parasite emerged at (" + startPos.getX() + ", " + startPos.getY() +
                "). Approach and possess the " + hostType + " host at (" + hostPos.getX() + ", " + hostPos.getY() + ")!");
        session.setGuest(guest);
        updateSection(session);

        activeRuns.put(runId, session);

        return buildRunResponse(session, null);
    }

    @Override
    public RunResponse processCommand(String runId, CommandRequest req)
            throws RunNotFoundException, ValidationException, DatabaseException,
            AbilityCooldownException, LieThresholdNotMetException {
        validateRunId(runId);
        ActiveRunSession session = activeRuns.get(runId.trim());
        if (session == null) {
            throw new RunNotFoundException("Active run session not found for id: " + runId);
        }
        if (req == null) {
            throw new ValidationException("CommandRequest cannot be null");
        }
        TurnEngine engine = session.getTurnEngine();
        if (engine.getRunState().isGameOver()) {
            throw new ValidationException("Run has already ended");
        }
        if (req.getCommandType() == null || req.getCommandType().trim().isEmpty()) {
            throw new ValidationException("Command type cannot be null or empty");
        }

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
            case "ATTACK" -> turnResult = attack(engine, req);
            case "ABILITY" -> turnResult = useAbility(session);
            case "EJECT" -> turnResult = eject(session);
            case "RECALL" -> {
                // a recall shows the true map of the section and doesn't use a turn (GDD)
                recall(session);
                return buildRunResponse(session, null);
            }
            default -> throw new ValidationException("Unknown command: " + cmdType);
        }

        if (turnResult.getMessage() != null && !turnResult.getMessage().trim().isEmpty()) {
            session.getEventLog().add(turnResult.getMessage());
        }

        if (turnResult.isGameOver()) {
            engine.getRunState().setGameOver(true);
        }

        if (turnResult.isFloorCompleted()) {
            recordFloorCompletion(session);
        }
        updateSection(session);

        return buildRunResponse(session, turnResult);
    }

    /** Host attack: strikes an enemy within 3 tiles with unobstructed line of sight. */
    private TurnResult attack(TurnEngine engine, CommandRequest req) throws ValidationException {
        Parasite parasite = engine.getActiveParasite();
        if (parasite == null || parasite.isHostless()) {
            throw new ValidationException("You need a host to attack.");
        }
        Position from = parasite.getPosition();
        Position target = new Position(req.getTargetX(), req.getTargetY());
        int dist = from.manhattanDistance(target);
        if (dist < 1 || dist > TurnEngine.HOST_ATTACK_RANGE) {
            throw new ValidationException("That target is out of reach.");
        }
        if (!TurnEngine.hasLineOfSight(engine.getBoard().getCurrentFloor(), from, target)) {
            throw new ValidationException("A wall blocks your line of sight.");
        }
        boolean enemyThere = engine.getBoard().getEntities().stream().anyMatch(e -> e instanceof Enemy enemy
                && enemy.isAlive() && e.getPosition().equals(target));
        if (!enemyThere) {
            throw new ValidationException("There's no enemy there.");
        }
        return engine.executeAttack(target);
    }

    /** Uses the current host's ability, then ends the turn. */
    private TurnResult useAbility(ActiveRunSession session) throws ValidationException, AbilityCooldownException {
        TurnEngine engine = session.getTurnEngine();
        Parasite parasite = engine.getActiveParasite();
        if (parasite == null || parasite.isHostless()) {
            throw new ValidationException("You need a host to use abilities.");
        }
        UseAbilityCommand ability = new UseAbilityCommand();
        if (!ability.isValid(engine.getBoard(), parasite, engine.getRunState())) {
            throw new AbilityCooldownException("Your host's ability isn't ready yet.");
        }
        Host host = parasite.getCurrentHost();
        Position at = host.getPosition();
        Floor floor = engine.getBoard().getCurrentFloor();
        ability.execute(engine.getBoard(), parasite, engine.getRunState());
        host.setCurrentState(EntityState.ABILITY);
        // Echo and Flare verify what they reveal, so lies among those tiles are caught (GDD D.6)
        String said;
        if (host instanceof BatHost) {
            int lies = engine.verifyArea(new EchoAbility().getRevealedArea(at, floor));
            said = "Echo maps the ground around you" + caught(lies);
        } else if (host instanceof ScoutHost) {
            int lies = engine.verifyArea(new FlareAbility().getRevealedArea(at, floor));
            said = "Flare lights up the tiles around you" + caught(lies);
        } else if (host instanceof GuardHost) {
            said = "Brace: you take half damage for 2 turns.";
        } else if (host instanceof MedicHost) {
            said = "Mend: your host recovers 10 life.";
        } else if (host instanceof DiverHost) {
            said = "Hydro Blast: pressurized wave hits enemies within 3 tiles.";
        } else if (host instanceof GhostHost) {
            said = "Phase: 3 charges to pass through walls, hazards, or attacks.";
        } else if (host instanceof MinerHost) {
            said = "Seismic Slam: 3x3 shockwave damages nearby enemies.";
        } else {
            said = "Your host used its ability.";
        }
        session.getEventLog().add(said);
        return engine.executeWait();
    }

    private static String caught(int lies) {
        return lies == 0 ? "." : lies == 1 ? ": 1 false memory exposed." : ": " + lies + " false memories exposed.";
    }

    @Override
    public RunResponse chooseRelic(String runId, String relicType) throws RunNotFoundException, ValidationException {
        validateRunId(runId);
        ActiveRunSession session = activeRuns.get(runId.trim());
        if (session == null) {
            throw new RunNotFoundException("Active run session not found for id: " + runId);
        }
        RelicType type;
        try {
            type = RelicType.valueOf(relicType == null ? "" : relicType.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ValidationException("Unknown relic: " + relicType);
        }
        RunState state = session.getTurnEngine().getRunState();
        if (!state.hasRelic(type)) {
            state.addRelic(type);
            PlayerEntity player = new PlayerEntity(session.getPlayerId(), session.getUsername(), session.getStartTime().toString());
            GameRunEntity run = new GameRunEntity(session.getRunId(), player, session.getSeed(), session.getStartTime().toString());
            // taken after the floor just cleared
            session.getRelics().add(new RunRelicEntity(UUID.randomUUID().toString(), run, type.name(),
                    Math.max(1, session.getFloorNumber() - 1)));
        }
        return buildRunResponse(session, null);
    }

    /** Leaves the host; only allowed after enough caught lies (GDD: 2). */
    private TurnResult eject(ActiveRunSession session) throws ValidationException, LieThresholdNotMetException {
        TurnEngine engine = session.getTurnEngine();
        Parasite parasite = engine.getActiveParasite();
        if (parasite == null || parasite.isHostless()) {
            throw new ValidationException("You have no host to leave.");
        }
        EjectCommand eject = new EjectCommand(true);
        if (!eject.isValid(engine.getBoard(), parasite, engine.getRunState())) {
            throw new LieThresholdNotMetException("You can't eject yet. Catch 2 lies on this host first.");
        }
        eject.execute(engine.getBoard(), parasite, engine.getRunState());
        session.getEventLog().add("You leave your host. Find a new one quickly.");
        return engine.executeWait();
    }

    /** Spends a recall: the true map of the current section is shown for 2 seconds. */
    private void recall(ActiveRunSession session) throws ValidationException {
        TurnEngine engine = session.getTurnEngine();
        RunState state = engine.getRunState();
        if (state.getRecallsRemaining() <= 0) {
            throw new ValidationException("No recalls left on this floor.");
        }
        new RecallCommand(state.getCurrentSectionIndex()).execute(engine.getBoard(), engine.getActiveParasite(), state);
        session.setPendingPreview(RecallCommand.RECALL_DURATION_SECONDS);
        session.getEventLog().add("You recall the true layout of this section.");
    }

    /**
     * Tracks which section the player is in. The first time a section is
     * entered its true terrain is previewed for 5, 4, 3 or 2 seconds (GDD).
     */
    private void updateSection(ActiveRunSession session) {
        TurnEngine engine = session.getTurnEngine();
        Parasite parasite = engine.getActiveParasite();
        if (parasite == null) {
            return;
        }
        Floor floor = engine.getBoard().getCurrentFloor();
        if (session.getPreviewedFloor() != session.getFloorNumber()) {
            session.getPreviewedSections().clear();
            session.setPreviewedFloor(session.getFloorNumber());
        }
        floor.getSectionForPosition(parasite.getPosition()).ifPresent(section -> {
            int index = section.getSectionIndex();
            engine.getRunState().setCurrentSectionIndex(index);
            if (session.getPreviewedSections().add(index)) {
                int order = session.getPreviewedSections().size() - 1;
                float seconds = PREVIEW_SECONDS[Math.min(order, PREVIEW_SECONDS.length - 1)];
                session.setPendingPreview(seconds);
                session.getEventLog().add("Section " + (order + 1) + " of " + floor.getSections().size() + ": memorise the layout.");
            }
        });
    }

    @Override
    public void endRun(String runId, boolean completed)
            throws RunNotFoundException, ValidationException, DatabaseException {
        validateRunId(runId);
        ActiveRunSession session = activeRuns.remove(runId.trim());
        if (session == null) {
            throw new RunNotFoundException("Active run session not found for id: " + runId);
        }
        if (session.isGuest()) {
            return; // guest runs have no profile to record them on
        }

        PlayerEntity playerEntity = new PlayerEntity(session.getPlayerId(), session.getUsername(), session.getStartTime().toString());
        GameRunEntity runEntity = new GameRunEntity(
                session.getRunId(),
                playerEntity,
                session.getSeed(),
                session.getStartTime().toString()
        );

        RunState runState = session.getTurnEngine().getRunState();
        int partialScore = completed ? 0 : Math.max(0, runState.getFloorTurnCount() * 5 - runState.getFloorLiesCaught() * 15);
        int finalScore = runState.getTotalScore() + partialScore;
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

        // Keep saved run when the player dies so they can still resume it; clear only on victory.
        if (completed) {
            saveGameDao.deleteSnapshot(session.getPlayerId());
        }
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

    @Override
    public void saveRun(String runId)
            throws RunNotFoundException, ValidationException, DatabaseException, SnapshotException {
        persistSave(runId, true);
    }

    @Override
    public void saveCheckpoint(String runId)
            throws RunNotFoundException, ValidationException, DatabaseException, SnapshotException {
        persistSave(runId, false);
    }

    private void persistSave(String runId, boolean closeRun)
            throws RunNotFoundException, ValidationException, DatabaseException, SnapshotException {
        validateRunId(runId);
        ActiveRunSession session = activeRuns.get(runId.trim());
        if (session == null) {
            throw new RunNotFoundException("Active run session not found for id: " + runId);
        }
        if (session.isGuest()) {
            throw new ValidationException("Guest runs can't be saved. Make a profile to save your runs.");
        }
        SavedRun saved = new SavedRun();
        saved.playerId = session.getPlayerId();
        saved.username = session.getUsername();
        saved.seed = session.getSeed();
        saved.floorNumber = session.getFloorNumber();
        saved.turnEngine = session.getTurnEngine();
        saved.hostType = session.getCurrentHostType();
        saved.startMillis = session.getStartTime().toEpochMilli();
        saved.hostTurnsHeld = session.getHostTurnsHeld();
        saved.hostDamageAbsorbed = session.getHostDamageAbsorbed();
        saved.previewedSections = new ArrayList<>(session.getPreviewedSections());
        saved.previewedFloor = session.getPreviewedFloor();
        List<String> log = new ArrayList<>(session.getEventLog());
        saved.eventLog = new ArrayList<>(log.subList(Math.max(0, log.size() - SAVED_LOG_LINES), log.size()));
        saved.floorStats = new ArrayList<>();
        for (FloorStatEntity stat : session.getFloorStats()) {
            saved.floorStats.add(new int[]{stat.getFloorNumber(), stat.getTurnsTaken(), stat.getParTurns(),
                    stat.getLiesCaught(), stat.getScore()});
        }
        byte[] data = snapshots.serialize(saved);
        saveGameDao.saveSnapshot(session.getPlayerId(), data, SnapshotSerializer.CURRENT_GENERATOR_VERSION);
        if (closeRun) {
            activeRuns.remove(runId.trim()); // save and quit: the run lives on in the save slot
        }
    }

    @Override
    public RunResponse resumeRun(String playerId)
            throws ResourceNotFoundException, ValidationException, DatabaseException, SnapshotException {
        if (playerId == null || playerId.isBlank()) {
            throw new ValidationException("Player id is required to resume a run");
        }
        String id = playerId.trim();
        byte[] data = saveGameDao.loadSnapshot(id)
                .orElseThrow(() -> new ResourceNotFoundException("There's no saved run on this profile."));
        SavedRun saved;
        try {
            saved = snapshots.deserialize(data, SavedRun.class);
        } catch (SnapshotCorruptedException e) {
            // the serializer's message is technical; the player only needs to know the save is unusable
            throw new SnapshotCorruptedException("This saved run is damaged and can't be loaded.", e);
        }
        if (!id.equals(saved.playerId) || saved.turnEngine == null || saved.floorNumber < 1) {
            throw new SnapshotCorruptedException("This saved run is damaged and can't be loaded.");
        }
        // floors share one random sequence, so replay the floors already played to get the same next ones
        FloorGenerator generator = new FloorGenerator(saved.seed);
        for (int n = 1; n <= saved.floorNumber; n++) {
            generator.generateFloor(n);
        }
        String runId = UUID.randomUUID().toString();
        ActiveRunSession session = new ActiveRunSession(runId, saved.playerId, saved.username, saved.seed,
                saved.floorNumber, generator, saved.turnEngine, saved.hostType, Instant.ofEpochMilli(saved.startMillis));
        session.setHostTurnsHeld(saved.hostTurnsHeld);
        session.setHostDamageAbsorbed(saved.hostDamageAbsorbed);
        session.getPreviewedSections().addAll(saved.previewedSections);
        session.setPreviewedFloor(saved.previewedFloor);
        session.getEventLog().addAll(saved.eventLog);
        session.getEventLog().add("Run resumed on floor " + saved.floorNumber + ".");
        PlayerEntity player = new PlayerEntity(saved.playerId, saved.username, session.getStartTime().toString());
        GameRunEntity runEntity = new GameRunEntity(runId, player, saved.seed, session.getStartTime().toString());
        for (int[] s : saved.floorStats) {
            session.getFloorStats().add(new FloorStatEntity(UUID.randomUUID().toString(), runEntity,
                    s[0], s[1], s[2], s[3], s[4]));
        }
        activeRuns.put(runId, session);
        return buildRunResponse(session, null);
    }

    private void recordFloorCompletion(ActiveRunSession session) {
        RunState state = session.getTurnEngine().getRunState();
        Floor currentFloor = session.getTurnEngine().getBoard().getCurrentFloor();

        PlayerEntity playerEntity = new PlayerEntity(session.getPlayerId(), session.getUsername(), session.getStartTime().toString());
        GameRunEntity runEntity = new GameRunEntity(session.getRunId(), playerEntity, session.getSeed(), session.getStartTime().toString());

        Parasite activeParasite = session.getTurnEngine().getActiveParasite();
        int hostLifeLeft = (activeParasite != null && !activeParasite.isHostless() && activeParasite.getCurrentHost() != null)
                ? activeParasite.getCurrentHost().getCurrentHp() : 0;
        int floorLies = state.getFloorLiesCaught();
        int floorTurns = state.getFloorTurnCount();
        int parTurns = currentFloor.getParTurns();
        int floorScore = Math.max(0, 500 + 2 * Math.max(0, hostLifeLeft)
                + 3 * Math.max(0, parTurns - floorTurns) - 15 * Math.max(0, floorLies));
        state.addScore(floorScore);
        session.setLastCompletedFloorLies(floorLies);

        FloorStatEntity stat = new FloorStatEntity(
                UUID.randomUUID().toString(),
                runEntity,
                session.getFloorNumber(),
                floorTurns,
                parTurns,
                floorLies,
                floorScore
        );
        session.getFloorStats().add(stat);

        // Advance run state to the next floor (resets floor turns, caught lies, and replenishes recalls)
        state.nextFloor();

        // Generate next floor
        int nextFloorNumber = session.getFloorNumber() + 1;
        session.setFloorNumber(nextFloorNumber);
        Floor nextFloor = session.getFloorGenerator().generateFloor(nextFloorNumber);

        Position nextStart = (nextFloor.getStartPosition() != null)
                ? nextFloor.getStartPosition() : new Position(1, 1);

        Parasite parasite = session.getTurnEngine().getActiveParasite();
        Host activeHost = (parasite != null && !parasite.isHostless()) ? parasite.getCurrentHost() : null;
        String hostType = (activeHost != null) ? activeHost.getName().toUpperCase() : session.getCurrentHostType();
        if (hostType == null || hostType.isBlank()) {
            hostType = "GUARD";
        }

        GameBoard board = session.getTurnEngine().getBoard();
        board.clearEntities();
        board.setCurrentFloor(nextFloor);

        if (parasite != null) {
            parasite.eject(); // Player always starts as parasite in every floor
            parasite.setPosition(nextStart);
            parasite.resetHostlessTimer();
            parasite.nextFloor();
            board.addEntity(parasite);
        }

        // Place starting host adjacent to nextStart so player can jump into it on turn 1
        Position nextHostPos = findAdjacentWalkableTile(nextFloor, nextStart);
        if (nextHostPos == null) {
            nextHostPos = new Position(nextStart.getX() + 1, nextStart.getY());
        }
        Host nextStartingHost = createHostEntity(hostType, "host_f" + nextFloorNumber + "_" + session.getRunId().substring(0, 8), nextHostPos);
        board.addEntity(nextStartingHost);

        // Populate newly generated unpossessed hosts and enemies on the new floor
        session.getFloorGenerator().populateEntities(board);
        session.getTurnEngine().refreshEnemyTelegraphs();

        // a fresh floor: the starting host's memory of it, and nothing verified yet
        session.getTurnEngine().beginFloor(nextStartingHost);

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

        // a preview or recall shows the true terrain of the current section for a few seconds
        float preview = session.takePendingPreview();
        Optional<Section> previewSection = preview > 0
                ? floor.getSections().stream()
                        .filter(s -> s.getSectionIndex() == runState.getCurrentSectionIndex()).findFirst()
                : Optional.empty();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Position pos = new Position(x, y);
                if (previewSection.isPresent() && previewSection.get().contains(x, y) && floor.inBounds(pos)) {
                    TileType actual = floor.getTile(pos).getActualType();
                    // previews show terrain and the exit only; hazards stay hidden (GDD)
                    tileDtos.add(new TileDto(x, y, actual.isHazard() ? TileType.FLOOR.name() : actual.name(),
                            false, false));
                    continue;
                }
                BeliefTile bTile = (beliefMap != null) ? beliefMap.getBelief(pos) : null;
                if (bTile != null) {
                    TileType believed = bTile.getBelievedType();
                    boolean verified = bTile.isVerified();
                    // every unverified tile shimmers the same way, so the view never tells a true memory
                    // from a false one; it also keeps previewed tiles (not shimmering) apart from
                    // memories; a believed hazard is never sent as a hazard (GDD FR-S1, D-13)
                    String shown = !verified && believed.isHazard() ? "CAUTION" : believed.name();
                    tileDtos.add(new TileDto(x, y, shown, !verified, verified));
                }
                // tiles the host knows nothing about are not sent at all, so they stay dark
            }
        }

        FloorDto floorDto = new FloorDto(width, height, tileDtos);
        floorDto.setTheme(floor.getTheme());

        // only what the parasite can see is sent: itself, its host, anything in view, and enemies
        // that announce an attack (GDD App. D.3, FR-S1); the rest of the floor stays unknown
        List<EntityDto> entityDtos = new ArrayList<>();
        Parasite viewer = engine.getActiveParasite();
        Position eye = viewer == null ? null : viewer.getPosition();
        Host body = viewer == null || viewer.isHostless() ? null : viewer.getCurrentHost();
        for (Entity e : engine.getBoard().getEntities()) {
            if (!e.isAlive()) {
                continue;
            }
            Position attack = e instanceof Enemy enemy ? enemy.getTelegraphedAttackTile() : null;
            Position next = e instanceof Enemy enemy ? enemy.getTelegraphedMove() : null;
            boolean self = e == viewer || e == body;
            boolean announced = attack != null || next != null;
            if (!self && !announced && !EntityVision.canSee(floor, eye, e.getPosition())) {
                continue;
            }
            int hp = (e instanceof Parasite p)
                    ? Math.min(p.getHostlessTurnsRemaining(), p.getCurrentHp())
                    : e.getCurrentHp();
            int maxHp = (e instanceof Parasite) ? Parasite.DEFAULT_HOSTLESS_TURNS : e.getMaxHp();
            EntityDto dto = new EntityDto(e.getId(), e.getName(), e.getPosition().getX(), e.getPosition().getY(),
                    hp, maxHp, announced, attack != null ? "ATTACK" : next != null ? "MOVE" : null);
            dto.setState(e.getCurrentState().name());
            if (attack != null) {
                dto.setAttackX(attack.getX());
                dto.setAttackY(attack.getY());
            }
            if (next != null) {
                dto.setNextX(next.getX());
                dto.setNextY(next.getY());
            }
            entityDtos.add(dto);
        }

        boolean isFloorComplete = (turnResult != null && turnResult.isFloorCompleted()) || runState.isVictory();
        boolean isGameOver = (turnResult != null && turnResult.isGameOver()) || runState.isGameOver();

        int responseFloorNumber = (turnResult != null && turnResult.isFloorCompleted() && !runState.isVictory())
                ? Math.max(1, session.getFloorNumber() - 1)
                : session.getFloorNumber();

        RunResponse response = new RunResponse(
                session.getRunId(),
                responseFloorNumber,
                runState.getCurrentSectionIndex(),
                preview,
                runState.getTrustScore(),
                runState.getTurnCount(),
                floorDto,
                entityDtos,
                new ArrayList<>(session.getEventLog()),
                isFloorComplete,
                isGameOver
        );
        response.setParTurns(floor.getParTurns());
        response.setRecallsRemaining(runState.getRecallsRemaining());
        int liesCaught = (turnResult != null && turnResult.isFloorCompleted())
                ? session.getLastCompletedFloorLies()
                : runState.getFloorLiesCaught();
        response.setLiesCaught(liesCaught);
        response.setSeed(session.getSeed());
        Parasite parasite = engine.getActiveParasite();
        if (parasite != null && !parasite.isHostless() && parasite.getCurrentHost() != null) {
            response.setPossessedHostId(parasite.getCurrentHost().getId());
            response.setAbilityCooldown(parasite.getCurrentHost().getCooldownRemaining());
        }
        return response;
    }

    private Position findAdjacentWalkableTile(Floor floor, Position center) {
        Direction[] dirs = {Direction.RIGHT, Direction.DOWN, Direction.UP, Direction.LEFT};
        for (Direction dir : dirs) {
            Position p = center.add(dir);
            if (floor.inBounds(p)) {
                Tile tile = floor.getTile(p);
                if (tile != null && tile.getActualType() == TileType.FLOOR) {
                    return p;
                }
            }
        }
        return null;
    }

    private Host createHostEntity(String hostType, String id, Position pos) {
        return switch (hostType) {
            case "SCOUT" -> new ScoutHost(id, pos);
            case "BAT" -> new BatHost(id, pos);
            case "MEDIC" -> new MedicHost(id, pos);
            case "DIVER" -> new DiverHost(id, pos);
            case "GHOST" -> new GhostHost(id, pos);
            case "MINER" -> new MinerHost(id, pos);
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
        private boolean guest;
        private final Set<Integer> previewedSections = new HashSet<>();
        private int previewedFloor = -1;
        private float pendingPreview;
        private int lastCompletedFloorLies = 0;

        public boolean isGuest() { return guest; }
        public void setGuest(boolean guest) { this.guest = guest; }
        public Set<Integer> getPreviewedSections() { return previewedSections; }
        public int getPreviewedFloor() { return previewedFloor; }
        public void setPreviewedFloor(int floor) { this.previewedFloor = floor; }
        public void setPendingPreview(float seconds) { this.pendingPreview = seconds; }
        public int getLastCompletedFloorLies() { return lastCompletedFloorLies; }
        public void setLastCompletedFloorLies(int lies) { this.lastCompletedFloorLies = lies; }

        /** Returns the preview time waiting to be sent and clears it, so it is sent once. */
        public float takePendingPreview() {
            float seconds = pendingPreview;
            pendingPreview = 0f;
            return seconds;
        }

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
        public void setHostTurnsHeld(int turns) { this.hostTurnsHeld = turns; }
        public void setHostDamageAbsorbed(int damage) { this.hostDamageAbsorbed = damage; }
    }

    /**
     * What goes into a save slot: the whole engine (board, entities, beliefs, run counters)
     * plus the session details around it. Only plain values and engine classes, so the
     * snapshot filter can check every class on the way back in.
     */
    private static final class SavedRun implements Serializable {
        private static final long serialVersionUID = 1L;
        private String playerId;
        private String username;
        private long seed;
        private int floorNumber;
        private TurnEngine turnEngine;
        private String hostType;
        private long startMillis;
        private int hostTurnsHeld;
        private int hostDamageAbsorbed;
        private ArrayList<Integer> previewedSections;
        private int previewedFloor;
        private ArrayList<String> eventLog;
        private ArrayList<int[]> floorStats; // floor, turns, par, lies, score
    }
}
