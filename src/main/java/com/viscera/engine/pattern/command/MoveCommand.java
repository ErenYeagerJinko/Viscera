package com.viscera.engine.pattern.command;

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

import java.io.Serial;
import java.util.Objects;
import java.util.Optional;

/**
 * Command representing player movement or directional melee attack / possession bump in a specified Direction.
 */
public class MoveCommand implements Command {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String COMMAND_NAME = "MOVE";

    private final Direction direction;

    public MoveCommand(Direction direction) {
        this.direction = Objects.requireNonNull(direction, "direction must not be null");
    }

    public Direction getDirection() {
        return direction;
    }

    @Override
    public String getCommandName() {
        return COMMAND_NAME;
    }

    @Override
    public boolean isValid(GameBoard board, Parasite parasite, RunState state) {
        if (!Command.super.isValid(board, parasite, state) || direction == null) {
            return false;
        }
        Floor floor = board.getCurrentFloor();
        if (floor == null) {
            return false;
        }

        Position currentPos = parasite.getPosition();
        if (currentPos == null) {
            return false;
        }

        Position targetPos = currentPos.add(direction);
        if (!floor.inBounds(targetPos)) {
            return false;
        }

        Tile tile = floor.getTile(targetPos);
        return tile != null && tile.getActualType().isPassable();
    }

    @Override
    public boolean execute(GameBoard board, Parasite parasite, RunState state) {
        if (!isValid(board, parasite, state)) {
            return false;
        }

        Position currentPos = parasite.getPosition();
        Position targetPos = currentPos.add(direction);
        Entity activePlayerEntity = parasite.isHostless() ? parasite : parasite.getCurrentHost();

        // Check for entity interactions on target tile (excluding passable hazards)
        Optional<Entity> occupant = board.getEntityAt(targetPos);
        if (occupant.isPresent() && !(occupant.get() instanceof Hazard)) {
            Entity entity = occupant.get();

            // 1. Unpossessed host encounter while hostless -> POSSESS
            if (parasite.isHostless() && entity instanceof Host unpossessedHost && unpossessedHost.isAlive()) {
                parasite.possess(unpossessedHost);
                return true;
            }

            // 2. Enemy encounter -> BUMP MELEE ATTACK
            if (entity instanceof Enemy enemy && enemy.isAlive()) {
                int damage = 4;
                if (!parasite.isHostless() && parasite.getCurrentHost() != null) {
                    damage = parasite.getCurrentHost().getBasicAttackDamage();
                }
                enemy.takeDamage(damage);
                if (!enemy.isAlive()) {
                    board.removeEntity(enemy);
                }
                return true;
            }

            // Tile is occupied by another unpassable entity
            return false;
        }

        // 3. Move active player entity and parasite
        if (activePlayerEntity != null) {
            activePlayerEntity.setPosition(targetPos);
        }
        parasite.setPosition(targetPos);

        // 4. Trigger hazards on target tile
        for (Hazard hazard : board.getEntitiesOfType(Hazard.class)) {
            if (hazard.isAlive() && targetPos.equals(hazard.getPosition())) {
                hazard.onEntityStep(activePlayerEntity != null ? activePlayerEntity : parasite);
            }
        }

        return true;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MoveCommand that = (MoveCommand) o;
        return direction == that.direction;
    }

    @Override
    public int hashCode() {
        return Objects.hash(direction);
    }

    @Override
    public String toString() {
        return "MoveCommand{direction=" + direction + "}";
    }
}
