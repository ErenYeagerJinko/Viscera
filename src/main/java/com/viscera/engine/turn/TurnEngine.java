package com.viscera.engine.turn;

import com.viscera.engine.belief.BeliefMap;
import com.viscera.engine.belief.BeliefTile;
import com.viscera.engine.belief.LieDetector;
import com.viscera.engine.model.Direction;
import com.viscera.engine.model.Enemy;
import com.viscera.engine.model.Entity;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Hazard;
import com.viscera.engine.model.Host;
import com.viscera.engine.model.Parasite;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.RunState;
import com.viscera.engine.model.Tile;
import com.viscera.engine.model.TileType;
import com.viscera.engine.pattern.command.Command;
import com.viscera.engine.pattern.observer.GameEventBus;

import java.io.Serial;
import java.io.Serializable;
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
        if (targetTile == null || !targetTile.getActualType().isPassable()) {
            return TurnResult.failure("Target tile is impassable wall: " + targetPos);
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
                boolean sameHostType = previousHost != null && previousHost.getClass().equals(targetHost.getClass());

                if (previousHost != null) {
                    previousHost.setPosition(currentPos);
                    parasite.eject();
                }

                parasite.possess(targetHost);

                if (sameHostType) {
                    // Same host jumping in same host resets stats like health to fresh first-possession state
                    targetHost.setCurrentHp(targetHost.getMaxHp() - 1);
                    targetHost.resetCooldowns();
                    targetHost.resetCaughtLies();
                }

                String msg = sameHostType
                        ? "Transferred into another " + targetHost.getName() + " (health and abilities restored)!"
                        : (previousHost != null
                                ? "Transformed into " + targetHost.getName() + "!"
                                : "Possessed " + targetHost.getName() + ".");
                return finalizeTurn(0, false, false, msg);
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
                }
                return finalizeTurn(0, false, false, msg);
            }
        }

        // Move active player entity
        activePlayerEntity.setPosition(targetPos);
        parasite.setPosition(targetPos);

        // Step on hazard
        for (Hazard hazard : board.getEntitiesOfType(Hazard.class)) {
            if (hazard.isAlive() && targetPos.equals(hazard.getPosition())) {
                int preHp = activePlayerEntity.getCurrentHp();
                hazard.onEntityStep(activePlayerEntity);
                int postHp = activePlayerEntity.getCurrentHp();
                damageDealtToPlayer += Math.max(0, preHp - postHp);
            }
        }

        // Check Exit Door
        if (targetTile.getActualType() == TileType.EXIT_DOOR) {
            floorCompleted = true;
        }

        // Verify adjacent tiles and catch lies
        lieCaughtThisTurn = verifySurroundings(targetPos, floor, parasite.getCurrentHost());

        return finalizeTurn(damageDealtToPlayer, lieCaughtThisTurn, floorCompleted, "Moved to " + targetPos + ".");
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
        boolean lieCaught = verifySurroundings(currentPos, floor, parasite.getCurrentHost());

        return finalizeTurn(0, lieCaught, false, "Player waited a turn.");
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

    private TurnResult finalizeTurn(int initialDamage, boolean lieCaught, boolean floorCompleted, String actionMessage) {
        Parasite parasite = getActiveParasite();
        if (parasite == null) {
            runState.setGameOver(true);
            return TurnResult.gameOver("Parasite not found.");
        }

        int totalDamageToPlayer = initialDamage;
        Host currentHost = parasite.getCurrentHost();

        // 1. Host Life Drain or Hostless Countdown
        if (currentHost != null && currentHost.isAlive()) {
            int preDrainHp = currentHost.getCurrentHp();
            currentHost.applyTurnDrain();
            totalDamageToPlayer += Math.max(0, preDrainHp - currentHost.getCurrentHp());
            currentHost.decrementCooldown();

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

            int dist = enemy.getPosition().manhattanDistance(playerPos);
            if (dist <= enemy.getDetectionRadius()) {
                // If adjacent, attack player
                if (dist == 1) {
                    int preHp = target.getCurrentHp();
                    target.takeDamage(enemy.getAttackPower());
                    totalEnemyDamage += Math.max(0, preHp - target.getCurrentHp());

                    if (target instanceof Host host && !host.isAlive()) {
                        parasite.eject();
                        target = parasite; // Remaining enemies hit parasite directly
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
                        }
                    }
                }
            }
        }

        return totalEnemyDamage;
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
            if (dist <= enemy.getDetectionRadius()) {
                if (dist == 1) {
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
        int bestDist = from.manhattanDistance(target);
        Position bestPos = null;

        for (Direction dir : Direction.values()) {
            if (dir == Direction.NONE) continue;
            Position candidate = from.add(dir);
            int dist = candidate.manhattanDistance(target);
            if (dist < bestDist) {
                bestDist = dist;
                bestPos = candidate;
            }
        }

        return bestPos;
    }

    private boolean verifySurroundings(Position center, Floor floor, Host host) {
        if (beliefMap == null || center == null || floor == null) {
            return false;
        }

        boolean caughtLie = false;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                Position p = new Position(center.getX() + dx, center.getY() + dy);
                if (floor.inBounds(p)) {
                    Tile actualTile = floor.getTile(p);
                    BeliefTile believedTile = beliefMap.getBelief(p);
                    if (actualTile != null && believedTile != null && !believedTile.isVerified()) {
                        if (lieDetector.verifyTile(actualTile, believedTile, host, runState)) {
                            caughtLie = true;
                        }
                    }
                }
            }
        }

        return caughtLie;
    }

    public Parasite getActiveParasite() {
        List<Parasite> parasites = board.getEntitiesOfType(Parasite.class);
        return parasites.isEmpty() ? null : parasites.get(0);
    }
}
