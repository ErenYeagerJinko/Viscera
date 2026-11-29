package com.viscera.engine.pattern.strategy;

import com.viscera.engine.model.Enemy;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Host;
import com.viscera.engine.model.Parasite;
import com.viscera.engine.model.Position;

import java.io.Serial;
import java.util.List;

/**
 * MinerHost signature ability: Seismic Slam.
 * Slams the drill into the ground, dealing AoE damage to all enemies in the surrounding 3x3 tiles.
 */
public class SeismicSlamAbility implements HostAbility {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String ABILITY_NAME = "Seismic Slam";
    public static final int COOLDOWN_TURNS = 3;
    public static final int DAMAGE = 10;
    public static final int RADIUS = 1; // 3x3 Chebyshev

    @Override
    public void execute(GameBoard board, Parasite parasite, Host host) {
        if (!canExecute(host) || board == null || host.getPosition() == null) {
            return;
        }
        Position origin = host.getPosition();
        List<Enemy> enemies = List.copyOf(board.getEntitiesOfType(Enemy.class));
        for (Enemy enemy : enemies) {
            if (!enemy.isAlive() || enemy.getPosition() == null) {
                continue;
            }
            int dx = Math.abs(enemy.getPosition().getX() - origin.getX());
            int dy = Math.abs(enemy.getPosition().getY() - origin.getY());
            if (dx <= RADIUS && dy <= RADIUS) {
                enemy.takeDamage(DAMAGE);
                if (!enemy.isAlive()) {
                    board.removeEntity(enemy);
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
