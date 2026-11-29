package com.viscera.engine.pattern.strategy;

import com.viscera.engine.model.Enemy;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Host;
import com.viscera.engine.model.Parasite;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.Tile;

import java.io.Serial;
import java.util.List;

/**
 * DiverHost signature ability: Hydro Blast.
 * Fires a pressurized water wave hitting enemies within range 3 and knocking them back 1 tile.
 */
public class HydroBlastAbility implements HostAbility {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String ABILITY_NAME = "Hydro Blast";
    public static final int COOLDOWN_TURNS = 3;
    public static final int DAMAGE = 10;
    public static final int RANGE = 3;

    @Override
    public void execute(GameBoard board, Parasite parasite, Host host) {
        if (!canExecute(host) || board == null || host.getPosition() == null) {
            return;
        }
        Floor floor = board.getCurrentFloor();
        if (floor == null) {
            return;
        }

        Position origin = host.getPosition();
        List<Enemy> enemies = List.copyOf(board.getEntitiesOfType(Enemy.class));
        for (Enemy enemy : enemies) {
            if (!enemy.isAlive() || enemy.getPosition() == null) {
                continue;
            }
            if (origin.manhattanDistance(enemy.getPosition()) <= RANGE) {
                enemy.takeDamage(DAMAGE);
                if (!enemy.isAlive()) {
                    board.removeEntity(enemy);
                } else {
                    // Knockback 1 tile away from Diver if not on origin, passable, and unoccupied
                    int dx = Integer.compare(enemy.getPosition().getX(), origin.getX());
                    int dy = Integer.compare(enemy.getPosition().getY(), origin.getY());
                    if (dx != 0 || dy != 0) {
                        Position pushed = new Position(enemy.getPosition().getX() + dx, enemy.getPosition().getY() + dy);
                        if (floor.inBounds(pushed) && !board.isOccupied(pushed)) {
                            Tile t = floor.getTile(pushed);
                            if (t != null && t.getActualType().isPassable()) {
                                enemy.setPosition(pushed);
                            }
                        }
                    }
                }
            }
        }
        host.triggerCooldown();
    }

    @Override
    public String getAbilityName() {
        return ABILITY_NAME;
    }

    @Override
    public int getCooldownTurns() {
        return COOLDOWN_TURNS;
    }
}
