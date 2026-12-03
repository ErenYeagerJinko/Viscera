package com.viscera.engine.turn;

import com.viscera.engine.belief.BeliefBuilder;
import com.viscera.engine.belief.BeliefMap;
import com.viscera.engine.belief.BeliefTile;
import com.viscera.engine.belief.LieDetector;
import com.viscera.engine.model.BomberEnemy;
import com.viscera.engine.model.CrawlerEnemy;
import com.viscera.engine.model.Direction;
import com.viscera.engine.model.Enemy;
import com.viscera.engine.model.Entity;
import com.viscera.engine.model.EntityState;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.GuardHost;
import com.viscera.engine.model.Hazard;
import com.viscera.engine.model.Host;
import com.viscera.engine.model.HunterEnemy;
import com.viscera.engine.model.LeechEnemy;
import com.viscera.engine.model.Parasite;
import com.viscera.engine.generation.SeededRandom;
import com.viscera.engine.model.PoisonGasVentHazard;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.RelicType;
import com.viscera.engine.model.RunState;
import com.viscera.engine.model.SpitterEnemy;
import com.viscera.engine.model.TankEnemy;
import com.viscera.engine.model.Tile;
import com.viscera.engine.model.TileType;
import com.viscera.engine.model.WardenBossEnemy;
import com.viscera.engine.pattern.command.Command;
import com.viscera.engine.pattern.observer.GameEventBus;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Authoritative turn execution simulation engine.
 * Orchestrates the canonical turn lifecycle:
 * 1. Player Command Resolution (Move / Attack / Possess / Ability)
 * 2. Tile Verification & Cognitive Lie Detection
 * 3. Hazard Discharges & Contact Resolution
 * 4. Enemy AI Actions (Detection, Pathfinding, Combat)
 * 5. Housekeeping (Host Life Drain, Hostless Timer, Cooldowns, Win/Loss Conditions)
 */
public class TurnEngine implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final GameBoard board;
    private final RunState runState;
    private final LieDetector lieDetector;
    private BeliefMap beliefMap;
    private GameEventBus eventBus;

    /** Trust lost per caught lie (GDD 3.5); Lie Detector Optic halves it. */
    public static final int TRUST_PER_LIE = 10;
    /** Trust gained when a host is possessed for the first time (GDD 3.5). */
    public static final int TRUST_PER_FRESH_HOST = 20;
    /** Maximum attack range for possessed hosts (3 tiles, blocked by walls). */
    public static final int HOST_ATTACK_RANGE = 3;
    /** Maximum damage an enemy hit deals to an exposed hostless parasite. */
    public static final int HOSTLESS_DAMAGE_CAP = 2;

    /** Each host's own memory of this floor, built when it is first needed (GDD D.3). */
    private HashMap<String, BeliefMap> hostBeliefs = new HashMap<>();
    /** Tiles verified on this floor; a fact about the true map, kept when the host changes. */
    private HashSet<Position> verifiedTiles = new HashSet<>();
    /** Hosts possessed at some point this run, so only a fresh one restores trust. */
    private HashSet<String> possessedHosts = new HashSet<>();

    public TurnEngine(GameBoard board, RunState runState) {
        this(board, runState, new LieDetector(), null);
    }

    public TurnEngine(GameBoard board, RunState runState, LieDetector lieDetector) {
        this(board, runState, lieDetector, null);
    }

    public TurnEngine(GameBoard board, RunState runState, LieDetector lieDetector, GameEventBus eventBus) {
        this.board = Objects.requireNonNull(board, "board must not be null");
        this.runState = Objects.requireNonNull(runState, "runState must not be null");
        this.lieDetector = (lieDetector != null) ? lieDetector : new LieDetector();
        this.eventBus = eventBus;
        this.beliefMap = null;
        refreshEnemyTelegraphs();
    }

    public GameBoard getBoard() {
        return board;
    }

    public RunState getRunState() {
        return runState;
    }

    public LieDetector getLieDetector() {
        return lieDetector;
    }

    public BeliefMap getBeliefMap() {
        return beliefMap;
    }

    public void setBeliefMap(BeliefMap beliefMap) {
        this.beliefMap = beliefMap;
    }

    /**
     * Starts a floor: forgets the last floor's memories and verified tiles and shows the first
     * host's memory of the new one.
     *
     * @param firstHost the host the player is about to take, whose memory is shown first
     */
    public void beginFloor(Host firstHost) {
        hostBeliefs().clear();
        verifiedTiles().clear();
        if (firstHost != null) {
            showBeliefsOf(firstHost);
        }
    }

    /**
     * Switches the shown memory to a host's own (GDD D.3). It is built the first time and then
     * kept, so the same host always remembers the same things; tiles already verified on this
     * floor stay verified whatever the host believes.
     *
     * @param host the host whose memory to show
     */
    public void showBeliefsOf(Host host) {
        Floor floor = board.getCurrentFloor();
        if (host == null || floor == null) {
            return;
        }
        BeliefMap memory = hostBeliefs().computeIfAbsent(host.getId(),
                id -> new BeliefBuilder(new SeededRandom(beliefSeed(host, floor))).constructBeliefMap(floor, host));
        for (Position p : verifiedTiles()) {
            Tile actual = floor.getTile(p);
            if (actual == null) {
                continue;
            }
            BeliefTile b = memory.getBelief(p);
            if (b == null) {
                b = new BeliefTile(p, actual.getActualType(), false);
                memory.putBelief(p, b);
            }
            b.setBelievedType(actual.getActualType());
            b.setVerified(true);
        }
        this.beliefMap = memory;
    }

    /** A seed for a host's memory from the run seed, the floor and where and what the host is. */
    private long beliefSeed(Host host, Floor floor) {
        Position p = host.getPosition();
        long h = runState.getSeed();
        h = h * 31 + floor.getFloorNumber();
        h = h * 31 + (p == null ? 0 : p.getX() * 1009L + p.getY());
        h = h * 31 + host.getClass().getSimpleName().hashCode();
        return h;
    }

    private HashMap<String, BeliefMap> hostBeliefs() {
        if (hostBeliefs == null) {
            hostBeliefs = new HashMap<>(); // a run saved before memories were kept per host
        }
        return hostBeliefs;
    }

    private HashSet<Position> verifiedTiles() {
        if (verifiedTiles == null) {
            verifiedTiles = new HashSet<>();
        }
        return verifiedTiles;
    }

    private HashSet<String> possessedHosts() {
        if (possessedHosts == null) {
            possessedHosts = new HashSet<>();
        }
        return possessedHosts;
    }

    public GameEventBus getEventBus() {
        return eventBus;
    }

    public void setEventBus(GameEventBus eventBus) {
        this.eventBus = eventBus;
    }

    /**
     * Executes a player move command in the specified direction.
     *
     * @param direction movement direction vector
     * @return outcome of the turn
     */
    public TurnResult executeMove(Direction direction) {
        if (direction == null || direction == Direction.NONE) {
            return executeWait();
        }

        Parasite parasite = getActiveParasite();
        if (parasite == null || !parasite.isAlive()) {
            return TurnResult.gameOver("Parasite is deceased.");
        }

        Entity activePlayerEntity = parasite.isHostless() ? parasite : parasite.getCurrentHost();
        Position currentPos = activePlayerEntity.getPosition();
        Position targetPos = currentPos.add(direction);
        Floor floor = board.getCurrentFloor();

        if (!floor.inBounds(targetPos)) {
            return TurnResult.failure("Target position out of bounds: " + targetPos);
        }

        Tile targetTile = floor.getTile(targetPos);
        boolean canPhaseWall = targetTile != null
                && targetTile.getActualType() == TileType.WALL
                && targetPos.getX() > 0 && targetPos.getX() < floor.getWidth() - 1
                && targetPos.getY() > 0 && targetPos.getY() < floor.getHeight() - 1
                && activePlayerEntity instanceof Host h && h.hasPhaseCharges();
        if (targetTile == null || (!targetTile.getActualType().isPassable() && !canPhaseWall)) {
            return TurnResult.failure("Target tile is impassable wall: " + targetPos);
        }
        if (canPhaseWall && activePlayerEntity instanceof Host h) {
            h.consumePhaseCharge();
        }

        int damageDealtToPlayer = 0;
        boolean lieCaughtThisTurn = false;
        boolean floorCompleted = false;

        // Check for entity interaction at target position
        Optional<Entity> occupant = board.getEntityAt(targetPos);
        if (occupant.isPresent()) {
            Entity entity = occupant.get();

            // Case A: Host encounter (hostless possession OR host-to-host body transform)
            if (entity instanceof Host targetHost && targetHost.isAlive() && targetHost != parasite.getCurrentHost()) {
                Host previousHost = parasite.getCurrentHost();
                if (previousHost != null) {
                    // the body left behind keeps the life it had: re-entering it later restores nothing
                    previousHost.setPosition(currentPos);
                    parasite.eject();
                }
                boolean fresh = possessedHosts().add(targetHost.getId());
                // possessing costs the new host 1 + swaps this floor (GDD 3.4), applied in possess()
                parasite.possess(targetHost);
                if (runState.hasRelic(RelicType.VIRAL_SYMBIOSIS)) {
                    targetHost.heal(1); // Viral Symbiosis: possession strain -1
                }
                if (!targetHost.isAlive()) {
                    // the strain of the jump was too much for a worn-out body: it dies and the
                    // parasite is left without a host
                    parasite.eject();
                    parasite.setPosition(targetPos);
                    board.removeEntity(targetHost);
                    boolean lie = verifySurroundings(targetPos, floor, null);
                    return finalizeTurn(0, lie, false, "The " + targetHost.getName()
                            + " was too weak to take you and collapses.", true);
                }
                if (fresh) {
                    runState.adjustTrust(TRUST_PER_FRESH_HOST);
                }
                showBeliefsOf(targetHost);
                String msg = previousHost != null
                        ? "Transformed into " + targetHost.getName() + "!"
                        : "Possessed " + targetHost.getName() + ".";
                boolean lie = verifySurroundings(targetPos, floor, targetHost);
                return finalizeTurn(0, lie, false, msg, true);
            }

            // Case B: Enemy encounter -> MELEE ATTACK
            if (entity instanceof Enemy enemy && enemy.isAlive()) {
                int playerDamage = 4; // default base strike
                if (!parasite.isHostless() && parasite.getCurrentHost() != null) {
                    playerDamage = parasite.getCurrentHost().getBasicAttackDamage();
                }
                enemy.takeDamage(playerDamage);
                String msg = "Attacked " + enemy.getName() + " for " + playerDamage + " damage.";
                if (!enemy.isAlive()) {
                    board.removeEntity(enemy);
                    msg += " " + enemy.getName() + " was defeated!";
                    if (enemy instanceof BomberEnemy bomber && !bomber.isDetonated()) {
                        damageDealtToPlayer += triggerBomberExplosion(bomber, parasite);
                    }
                }
                return finalizeTurn(damageDealtToPlayer, false, false, msg, false);
            }
        }

        // Move active player entity
        activePlayerEntity.setPosition(targetPos);
        activePlayerEntity.setCurrentState(EntityState.MOVE);
        parasite.setPosition(targetPos);
        if (activePlayerEntity instanceof Host movingHost) {
            movingHost.onHostMove();
        }

        // Step on hazard
        StringBuilder hazardMsg = new StringBuilder();
        damageDealtToPlayer += applyHazardAt(targetPos, activePlayerEntity, hazardMsg);

        // Check Exit Door
        if (targetTile.getActualType() == TileType.EXIT_DOOR) {
            floorCompleted = true;
        }

        // Verify adjacent tiles and catch lies
        lieCaughtThisTurn = verifySurroundings(targetPos, floor, parasite.getCurrentHost());

        String moveMsg = "Moved to " + targetPos + "." + hazardMsg;
        return finalizeTurn(damageDealtToPlayer, lieCaughtThisTurn, floorCompleted, moveMsg, true);
    }

    /**
     * Checks whether there is an unobstructed line of sight between two positions.
     * Intermediate tiles that block vision (such as solid walls) obstruct attacks.
     */
    public static boolean hasLineOfSight(Floor floor, Position from, Position to) {
        if (floor == null || from == null || to == null) {
            return false;
        }
        int x0 = from.getX();
        int y0 = from.getY();
        int x1 = to.getX();
        int y1 = to.getY();
        int dx = Math.abs(x1 - x0);
        int dy = Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1;
        int sy = y0 < y1 ? 1 : -1;
        int err = dx - dy;

        int cx = x0;
        int cy = y0;
        while (cx != x1 || cy != y1) {
            if (cx != x0 || cy != y0) {
                Position p = new Position(cx, cy);
                if (!floor.inBounds(p)) {
                    return false;
                }
                Tile tile = floor.getTile(p);
                if (tile == null || tile.getActualType().isBlocksVision()) {
                    return false;
                }
            }
            int e2 = 2 * err;
            if (e2 > -dy) {
                err -= dy;
                cx += sx;
            }
            if (e2 < dx) {
                err += dx;
                cy += sy;
            }
        }
        return true;
    }

    /**
     * Executes a host attack against an enemy at {@code targetPos} within {@link #HOST_ATTACK_RANGE}
     * and unobstructed line of sight.
     */
    public TurnResult executeAttack(Position targetPos) {
        Parasite parasite = getActiveParasite();
        if (parasite == null || !parasite.isAlive()) {
            return TurnResult.gameOver("Parasite is deceased.");
        }
        if (parasite.isHostless() || parasite.getCurrentHost() == null) {
            return TurnResult.failure("You need a host to attack.");
        }
        Floor floor = board.getCurrentFloor();
        if (targetPos == null || !floor.inBounds(targetPos)) {
            return TurnResult.failure("Target position out of bounds.");
        }
        Host host = parasite.getCurrentHost();
        Position from = host.getPosition();
        int dist = from.manhattanDistance(targetPos);
        if (dist < 1 || dist > HOST_ATTACK_RANGE) {
            return TurnResult.failure("That target is out of reach.");
        }
        if (!hasLineOfSight(floor, from, targetPos)) {
            return TurnResult.failure("A wall blocks your line of sight.");
        }
        Optional<Entity> occupant = board.getEntityAt(targetPos);
        if (occupant.isEmpty() || !(occupant.get() instanceof Enemy enemy) || !enemy.isAlive()) {
            return TurnResult.failure("There's no enemy there.");
        }
        int playerDamage = host.getBasicAttackDamage();
        int explosionDamage = 0;
        enemy.takeDamage(playerDamage);
        String msg = "Attacked " + enemy.getName() + " for " + playerDamage + " damage.";
        if (!enemy.isAlive()) {
            board.removeEntity(enemy);
            msg += " " + enemy.getName() + " was defeated!";
            if (enemy instanceof BomberEnemy bomber && !bomber.isDetonated()) {
                explosionDamage += triggerBomberExplosion(bomber, parasite);
            }
        }
        return finalizeTurn(explosionDamage, false, false, msg, false);
    }

    /**
     * Executes a wait / skip command, keeping the player stationary while advancing simulation.
     *
     * @return outcome of the turn
     */
    public TurnResult executeWait() {
        Parasite parasite = getActiveParasite();
        if (parasite == null || !parasite.isAlive()) {
            runState.setGameOver(true);
            return TurnResult.gameOver("Parasite is deceased.");
        }

        Position currentPos = parasite.getPosition();
        Floor floor = board.getCurrentFloor();
        Entity activePlayerEntity = (parasite.getCurrentHost() != null) ? parasite.getCurrentHost() : parasite;
        StringBuilder hazardMsg = new StringBuilder();
        int hazardDamage = applyHazardAt(currentPos, activePlayerEntity, hazardMsg);
        boolean lieCaught = verifySurroundings(currentPos, floor, parasite.getCurrentHost());

        String waitMsg = hazardDamage > 0 ? hazardMsg.toString().trim() : "Player waited a turn.";
        return finalizeTurn(hazardDamage, lieCaught, false, waitMsg, false);
    }

    private int applyHazardAt(Position pos, Entity activePlayerEntity, StringBuilder messageOut) {
        int damage = 0;
        for (Hazard hazard : board.getEntitiesOfType(Hazard.class)) {
            if (hazard.isAlive() && pos.equals(hazard.getPosition())) {
                if (activePlayerEntity instanceof Host h && h.hasPhaseCharges()) {
                    h.consumePhaseCharge();
                    continue;
                }
                int preHp = activePlayerEntity.getCurrentHp();
                hazard.onEntityStep(activePlayerEntity);
                int postHp = activePlayerEntity.getCurrentHp();
                int hit = Math.max(0, preHp - postHp);
                damage += hit;
                if (hit > 0 && messageOut != null) {
                    messageOut.append(" ").append(hazard.getName()).append(" deals ").append(hit).append(" damage!");
                }
            }
        }
        return damage;
    }

    /**
     * Executes an encapsulated GoF Command pattern object.
     *
     * @param command user action command
     * @return outcome of the turn
     */
    public TurnResult executeTurn(Command command) {
        if (command == null) {
            return executeWait();
        }
        // When GoF Command classes are instantiated, delegates execution through move or wait
        return executeWait();
    }

    private TurnResult finalizeTurn(int initialDamage, boolean lieCaught, boolean floorCompleted, String actionMessage, boolean hostMoved) {
        Parasite parasite = getActiveParasite();
        if (parasite == null) {
            runState.setGameOver(true);
            return TurnResult.gameOver("Parasite not found.");
        }

        int totalDamageToPlayer = initialDamage;
        Host currentHost = parasite.getCurrentHost();

        // Trust at 0: the host rebels and throws the parasite out (GDD 3.5)
        if (lieCaught && currentHost != null && runState.getTrustScore() <= 0) {
            parasite.eject();
            actionMessage = (actionMessage == null ? "" : actionMessage + " ")
                    + "Your host no longer trusts you and casts you out!";
            currentHost = null;
        }

        // 1. Host Life Drain or Hostless Countdown
        if (currentHost != null && currentHost.isAlive()) {
            int preDrainHp = currentHost.getCurrentHp();
            currentHost.applyTurnDrain();
            if (runState.hasRelic(RelicType.VIRAL_SYMBIOSIS) && runState.getTurnCount() % 3 == 2
                    && currentHost.isAlive() && currentHost.getCurrentHp() < preDrainHp) {
                currentHost.heal(1); // Viral Symbiosis: drain reduced by 1 every 3rd turn
            }
            totalDamageToPlayer += Math.max(0, preDrainHp - currentHost.getCurrentHp());
            if (hostMoved || currentHost.getMovesPerLifeDrain() == 0) {
                currentHost.decrementCooldown();
            }

            if (!currentHost.isAlive()) {
                parasite.eject();
            }
        } else if (parasite.isHostless()) {
            parasite.decrementHostlessTurns();
            if (parasite.getHostlessTurnsRemaining() <= 0) {
                parasite.takeDamage(parasite.getCurrentHp());
                runState.setGameOver(true);
                return TurnResult.gameOver("Parasite expired without a host.");
            }
        }

        // 2. Enemy AI Turn
        int enemyDamage = resolveEnemyTurns(parasite);
        totalDamageToPlayer += enemyDamage;

        // Brace wears off a turn at a time
        if (parasite.getCurrentHost() != null) {
            parasite.getCurrentHost().tickBrace();
        }

        // 3. Increment Run Turns
        runState.incrementTurn();

        // 4. Refresh enemy telegraphs for the next turn
        refreshEnemyTelegraphs();

        // 5. Check Defeat or Floor Clear
        if (!parasite.isAlive()) {
            runState.setGameOver(true);
            return TurnResult.gameOver("Parasite perished. Game over.");
        }

        if (floorCompleted) {
            return TurnResult.floorComplete("Floor completed successfully!");
        }

        return new TurnResult(true, totalDamageToPlayer, lieCaught, false, false, actionMessage, TurnPhase.POST_TURN_CHECK);
    }

    /** An enemy's detection radius; Phantom Stride reduces by 1, Guard's heavy footsteps increase by 20%. */
    private int detectionRadius(Enemy enemy) {
        int base = enemy.getDetectionRadius() - (runState.hasRelic(RelicType.PHANTOM_STRIDE) ? 1 : 0);
        Parasite parasite = getActiveParasite();
        if (parasite != null && !parasite.isHostless() && parasite.getCurrentHost() instanceof GuardHost) {
            base = (int) Math.ceil(base * 1.20);
        }
        return Math.max(1, base);
    }

    private int resolveEnemyTurns(Parasite parasite) {
        Entity target = parasite.isHostless() ? parasite : parasite.getCurrentHost();
        if (target == null || !target.isAlive()) {
            return 0;
        }

        int totalEnemyDamage = 0;
        Position playerPos = target.getPosition();
        List<Enemy> enemies = board.getEntitiesOfType(Enemy.class);

        for (Enemy enemy : enemies) {
            if (!enemy.isAlive()) {
                continue;
            }
            enemy.setCurrentState(EntityState.IDLE);

            int dist = enemy.getPosition().manhattanDistance(playerPos);
            Floor floor = board.getCurrentFloor();
            boolean inAttackRange = dist <= enemy.getAttackRange() && hasLineOfSight(floor, enemy.getPosition(), playerPos);
            if (enemy instanceof WardenBossEnemy warden && inAttackRange) {
                warden.decrementAddSpawnTimer();
                if (warden.canSpawnAdds()) {
                    spawnRandomEnemyNearHost(playerPos, board);
                    warden.resetAddSpawnTimer();
                }
            }
            if (inAttackRange || dist <= detectionRadius(enemy)) {
                if (enemy instanceof BomberEnemy bomber) {
                    if (dist <= 1 && !bomber.isDetonated()) {
                        totalEnemyDamage += triggerBomberExplosion(bomber, parasite);
                        target = parasite.isHostless() ? parasite : parasite.getCurrentHost();
                        continue;
                    }
                    // Bombers rush toward contact range rather than detonating from afar
                }
                if (inAttackRange && !(enemy instanceof BomberEnemy)) {
                    boolean useAbility = enemy.canUseAbilityThisTurn();
                    if (target instanceof Host h && h.hasPhaseCharges()) {
                        h.consumePhaseCharge();
                        enemy.setCurrentState(useAbility ? EntityState.ABILITY : EntityState.ATTACK);
                        if (useAbility) {
                            enemy.triggerAbilityCooldown();
                        }
                    } else {
                        int preHp = target.getCurrentHp();
                        int power = enemy.getAttackPower();
                        if (useAbility) {
                            enemy.setCurrentState(EntityState.ABILITY);
                            enemy.triggerAbilityCooldown();
                            if (enemy instanceof TankEnemy) {
                                power += TankEnemy.HEAVY_CANNON_BONUS;
                            } else if (enemy instanceof SpitterEnemy) {
                                deploySpitterAcid(playerPos);
                            }
                        } else {
                            enemy.setCurrentState(EntityState.ATTACK);
                        }
                        if (target instanceof Host && runState.hasRelic(RelicType.IRON_PLATING)) {
                            power = Math.max(1, power - 1); // Iron Plating: -1 from every hit, at least 1
                        }
                        if (target instanceof Parasite) {
                            power = Math.min(HOSTLESS_DAMAGE_CAP, power);
                        }
                        target.takeDamage(power);
                        int dealt = Math.max(0, preHp - target.getCurrentHp());
                        totalEnemyDamage += dealt;
                        if (useAbility && enemy instanceof LeechEnemy && dealt > 0) {
                            enemy.heal(dealt);
                        }

                        if (target instanceof Host host && !host.isAlive()) {
                            parasite.eject();
                            target = parasite; // Remaining enemies hit parasite directly
                        }
                    }
                } else if (enemy.canActThisTurn(runState.getTurnCount())) {
                    // Step towards player or follow telegraphed move
                    Position nextStep = enemy.getTelegraphedMove();
                    if (nextStep == null || !board.getCurrentFloor().inBounds(nextStep) || board.isOccupied(nextStep)) {
                        nextStep = getStepTowards(enemy.getPosition(), playerPos);
                    }
                    if (nextStep != null && board.getCurrentFloor().inBounds(nextStep) && !board.isOccupied(nextStep)) {
                        Tile tile = board.getCurrentFloor().getTile(nextStep);
                        if (tile != null && tile.getActualType().isPassable()) {
                            enemy.setPosition(nextStep);
                            enemy.setCurrentState(EntityState.MOVE);
                        }
                    }
                }
            }
            enemy.decrementAbilityCooldown();
        }

        return totalEnemyDamage;
    }

    private void spawnRandomEnemyNearHost(Position hostPos, GameBoard gameBoard) {
        Floor floor = gameBoard.getCurrentFloor();
        if (floor == null || hostPos == null) {
            return;
        }
        List<Position> candidates = new java.util.ArrayList<>();
        for (int targetDist : new int[]{4, 3, 5}) {
            for (int dy = -targetDist; dy <= targetDist; dy++) {
                int rem = targetDist - Math.abs(dy);
                for (int dx : rem == 0 ? new int[]{0} : new int[]{-rem, rem}) {
                    Position p = new Position(hostPos.getX() + dx, hostPos.getY() + dy);
                    if (!floor.inBounds(p)) continue;
                    Tile tile = floor.getTile(p);
                    if (tile != null && tile.getActualType() == TileType.FLOOR && !gameBoard.isOccupied(p)) {
                        candidates.add(p);
                    }
                }
            }
            if (!candidates.isEmpty()) {
                break;
            }
        }
        if (candidates.isEmpty()) {
            return;
        }
        SeededRandom rng = new SeededRandom(runState.getSeed() ^ (runState.getTurnCount() * 0x9E3779B97F4A7C15L));
        Position spawnPos = candidates.get(rng.nextInt(candidates.size()));
        String id = "warden_add_t" + runState.getTurnCount() + "_" + spawnPos.getX() + "_" + spawnPos.getY();
        Enemy add = switch (rng.nextInt(5)) {
            case 0 -> new CrawlerEnemy(id, spawnPos);
            case 1 -> new BomberEnemy(id, spawnPos);
            case 2 -> new LeechEnemy(id, spawnPos);
            case 3 -> new SpitterEnemy(id, spawnPos);
            default -> new HunterEnemy(id, spawnPos);
        };
        gameBoard.addEntity(add);
    }

    private int triggerBomberExplosion(BomberEnemy bomber, Parasite parasite) {
        if (bomber == null || bomber.isDetonated()) {
            return 0;
        }
        bomber.setDetonated(true);
        bomber.takeDamage(bomber.getCurrentHp());
        board.removeEntity(bomber);

        Floor floor = board.getCurrentFloor();
        Entity target = parasite.isHostless() ? parasite : parasite.getCurrentHost();
        int playerDamage = 0;

        for (Position p : bomber.getExplosionArea()) {
            if (!floor.inBounds(p) || !hasLineOfSight(floor, bomber.getPosition(), p)) {
                continue;
            }
            if (target != null && target.isAlive() && target.getPosition().equals(p)) {
                if (target instanceof Host h && h.hasPhaseCharges()) {
                    h.consumePhaseCharge();
                } else {
                    int preHp = target.getCurrentHp();
                    int power = BomberEnemy.BASE_POWER;
                    if (target instanceof Host && runState.hasRelic(RelicType.IRON_PLATING)) {
                        power = Math.max(1, power - 1);
                    }
                    if (target instanceof Parasite) {
                        power = Math.min(HOSTLESS_DAMAGE_CAP, power);
                    }
                    target.takeDamage(power);
                    playerDamage += Math.max(0, preHp - target.getCurrentHp());
                    if (target instanceof Host host && !host.isAlive()) {
                        parasite.eject();
                        target = parasite;
                    }
                }
            }
        }
        return playerDamage;
    }

    private void deploySpitterAcid(Position center) {
        Floor floor = board.getCurrentFloor();
        if (floor == null || center == null) {
            return;
        }
        for (Direction dir : Direction.values()) {
            if (dir == Direction.NONE) continue;
            Position p = center.add(dir);
            if (!floor.inBounds(p)) continue;
            Tile t = floor.getTile(p);
            if (t != null && t.getActualType() == TileType.FLOOR && !board.isOccupied(p)) {
                board.addEntity(new PoisonGasVentHazard("acid_" + p.getX() + "_" + p.getY(), p));
            }
        }
    }

    /**
     * Refreshes the telegraphed moves and attacks for all living enemies on turn N,
     * allowing the client UI step indicators to display where enemies will step or strike.
     */
    public void refreshEnemyTelegraphs() {
        Parasite parasite = getActiveParasite();
        if (parasite == null || !parasite.isAlive()) {
            for (Enemy enemy : board.getEntitiesOfType(Enemy.class)) {
                enemy.clearTelegraph();
            }
            return;
        }
        Entity target = parasite.isHostless() ? parasite : parasite.getCurrentHost();
        if (target == null || !target.isAlive()) {
            for (Enemy enemy : board.getEntitiesOfType(Enemy.class)) {
                enemy.clearTelegraph();
            }
            return;
        }

        Position playerPos = target.getPosition();
        Floor floor = board.getCurrentFloor();
        int nextTurn = runState.getTurnCount() + 1;
        java.util.Set<Position> reservedMoves = new java.util.HashSet<>();

        for (Enemy enemy : board.getEntitiesOfType(Enemy.class)) {
            if (!enemy.isAlive()) {
                enemy.clearTelegraph();
                continue;
            }

            int dist = enemy.getPosition().manhattanDistance(playerPos);
            boolean inAttackRange = dist <= enemy.getAttackRange() && hasLineOfSight(floor, enemy.getPosition(), playerPos);
            if (inAttackRange || dist <= detectionRadius(enemy)) {
                boolean attacksNow = (enemy instanceof BomberEnemy) ? dist <= 1 : inAttackRange;
                if (attacksNow) {
                    enemy.setTelegraphedAttackTile(playerPos);
                    enemy.setTelegraphedMove(null);
                } else if (enemy.canActThisTurn(nextTurn)) {
                    Position nextStep = getStepTowards(enemy.getPosition(), playerPos);
                    if (nextStep != null && floor.inBounds(nextStep) && !board.isOccupied(nextStep) && !reservedMoves.contains(nextStep)) {
                        Tile tile = floor.getTile(nextStep);
                        if (tile != null && tile.getActualType().isPassable()) {
                            enemy.setTelegraphedMove(nextStep);
                            enemy.setTelegraphedAttackTile(null);
                            reservedMoves.add(nextStep);
                        } else {
                            enemy.clearTelegraph();
                        }
                    } else {
                        enemy.clearTelegraph();
                    }
                } else {
                    enemy.clearTelegraph();
                }
            } else {
                enemy.clearTelegraph();
            }
        }
    }

    private Position getStepTowards(Position from, Position target) {
        Floor floor = board.getCurrentFloor();
        if (floor == null || from == null || target == null || from.equals(target)) {
            return null;
        }

        // BFS around walls and occupied tiles to avoid getting stuck on obstacles
        java.util.Queue<Position> queue = new java.util.ArrayDeque<>();
        java.util.Map<Position, Position> parent = new java.util.HashMap<>();
        java.util.Set<Position> visited = new java.util.HashSet<>();
        queue.add(from);
        visited.add(from);

        boolean found = false;
        while (!queue.isEmpty()) {
            Position curr = queue.poll();
            if (curr.equals(target)) {
                found = true;
                break;
            }
            for (Direction dir : Direction.values()) {
                if (dir == Direction.NONE) continue;
                Position next = curr.add(dir);
                if (!floor.inBounds(next) || visited.contains(next)) continue;
                Tile tile = floor.getTile(next);
                if (tile == null || !tile.getActualType().isPassable()) continue;
                if (!next.equals(target) && board.isOccupied(next)) continue;
                visited.add(next);
                parent.put(next, curr);
                queue.add(next);
            }
        }

        if (found) {
            Position step = target;
            while (step != null && !from.equals(parent.get(step))) {
                step = parent.get(step);
            }
            if (step != null) {
                return step;
            }
        }

        // Fallback to greedy passable neighbor if no full path exists
        int bestDist = from.manhattanDistance(target);
        Position bestPos = null;
        for (Direction dir : Direction.values()) {
            if (dir == Direction.NONE) continue;
            Position candidate = from.add(dir);
            if (!floor.inBounds(candidate) || board.isOccupied(candidate)) continue;
            Tile tile = floor.getTile(candidate);
            if (tile == null || !tile.getActualType().isPassable()) continue;
            int dist = candidate.manhattanDistance(target);
            if (dist < bestDist) {
                bestDist = dist;
                bestPos = candidate;
            }
        }
        return bestPos;
    }

    /**
     * Step 2 of a turn (GDD 3.5, D-05): the tiles around the parasite are verified. Terrain is
     * verified from next door; a hazard only by standing on it, so a hazard remembered as floor
     * can still hurt and be caught as a lie. Sensory Web widens the ring by one.
     */
    private boolean verifySurroundings(Position center, Floor floor, Host host) {
        if (beliefMap == null || center == null || floor == null) {
            return false;
        }
        int radius = 1 + (runState.hasRelic(RelicType.SENSORY_WEB) ? 1 : 0);
        List<Position> ring = new java.util.ArrayList<>();
        for (int dy = -radius; dy <= radius; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                Position p = new Position(center.getX() + dx, center.getY() + dy);
                Tile actual = floor.inBounds(p) ? floor.getTile(p) : null;
                boolean contact = dx == 0 && dy == 0;
                if (actual != null && (contact || !actual.getActualType().isHazard())) {
                    ring.add(p);
                }
            }
        }
        return verify(ring, host) > 0;
    }

    /**
     * Verifies a set of tiles, for example the area an Echo or a Flare reveals. Hazards in it are
     * verified too. Each tile whose remembered type was wrong is a caught lie: it counts on the
     * host and the run and costs trust.
     *
     * @param tiles the tiles to verify
     * @return how many lies were caught
     */
    public int verifyArea(Collection<Position> tiles) {
        Parasite parasite = getActiveParasite();
        return verify(tiles, parasite == null ? null : parasite.getCurrentHost());
    }

    private int verify(Collection<Position> tiles, Host host) {
        Floor floor = board.getCurrentFloor();
        if (beliefMap == null || floor == null) {
            return 0;
        }
        int lies = 0;
        for (Position p : tiles) {
            Tile actual = floor.inBounds(p) ? floor.getTile(p) : null;
            if (actual == null) {
                continue;
            }
            verifiedTiles().add(p);
            BeliefTile believed = beliefMap.getBelief(p);
            if (believed == null) {
                // a tile the host had no memory of: now known, but not a lie (GDD D.4)
                BeliefTile known = new BeliefTile(p, actual.getActualType(), false);
                known.setVerified(true);
                beliefMap.putBelief(p, known);
                actual.setVerified(true);
            } else if (!believed.isVerified()) {
                boolean wrong = believed.getBelievedType() != actual.getActualType();
                // one false memory is one lie: the rest of an exposed patch is put right quietly
                if (wrong && beliefMap.exposePatch(believed.getPatch())) {
                    lieDetector.verifyTile(actual, believed, host, runState);
                    lies++;
                    runState.adjustTrust(-(runState.hasRelic(RelicType.LIE_DETECTOR_OPTIC)
                            ? TRUST_PER_LIE / 2 : TRUST_PER_LIE));
                } else {
                    lieDetector.verifyTile(actual, believed);
                }
            }
        }
        return lies;
    }

    public Parasite getActiveParasite() {
        List<Parasite> parasites = board.getEntitiesOfType(Parasite.class);
        return parasites.isEmpty() ? null : parasites.get(0);
    }
}
