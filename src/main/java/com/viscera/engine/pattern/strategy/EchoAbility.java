package com.viscera.engine.pattern.strategy;

import com.viscera.engine.model.BatHost;
import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Host;
import com.viscera.engine.model.Parasite;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.Tile;

import java.io.Serial;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Strategy implementation of the BatHost signature ability: Echo.
 * Emits an ultrasonic sonar wave revealing and verifying all true ground terrain
 * within an expansive radius of 5 tiles around the host.
 */
public class EchoAbility implements HostAbility {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String ABILITY_NAME = "Echo";
    public static final int COOLDOWN_TURNS = 5;
    public static final int ECHO_RADIUS = 5;

    public EchoAbility() {
    }

    @Override
    public void execute(GameBoard board, Parasite parasite, Host host) {
        if (!canExecute(host) || board == null || host.getPosition() == null) {
            return;
        }

        Floor floor = board.getCurrentFloor();
        if (floor == null) {
            return;
        }

        Position center = host.getPosition();
        List<Position> revealed = getRevealedArea(center, floor);

        for (Position p : revealed) {
            Tile tile = floor.getTile(p);
            if (tile != null) {
                tile.setVerified(true);
            }
        }

        host.triggerCooldown();
    }

    /**
     * Calculates the circular area of tiles revealed by the sonar echo (Euclidean radius <= 5).
     *
     * @param center origin coordinate of the emission
     * @param floor  active floor matrix bounds
     * @return unmodifiable list of in-bounds revealed tile positions
     */
    public List<Position> getRevealedArea(Position center, Floor floor) {
        if (center == null || floor == null) {
            return Collections.emptyList();
        }

        List<Position> area = new ArrayList<>();
        int rSquared = ECHO_RADIUS * ECHO_RADIUS;

        for (int dy = -ECHO_RADIUS; dy <= ECHO_RADIUS; dy++) {
            for (int dx = -ECHO_RADIUS; dx <= ECHO_RADIUS; dx++) {
                if (dx * dx + dy * dy <= rSquared) {
                    Position pos = new Position(center.getX() + dx, center.getY() + dy);
                    if (floor.inBounds(pos)) {
                        area.add(pos);
                    }
                }
            }
        }

        return Collections.unmodifiableList(area);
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
