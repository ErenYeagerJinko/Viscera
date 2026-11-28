package com.viscera.engine.pattern.strategy;

import com.viscera.engine.model.Floor;
import com.viscera.engine.model.GameBoard;
import com.viscera.engine.model.Host;
import com.viscera.engine.model.Parasite;
import com.viscera.engine.model.Position;
import com.viscera.engine.model.ScoutHost;
import com.viscera.engine.model.Tile;

import java.io.Serial;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Strategy implementation of the ScoutHost signature ability: Flare.
 * Launches an incendiary illumination flare to a designated coordinate,
 * permanently revealing and verifying true terrain in a 3x3 radius.
 */
public class FlareAbility implements HostAbility {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String ABILITY_NAME = "Flare";
    public static final int COOLDOWN_TURNS = 7;
    public static final int RADIUS = 8; // Much larger reveal area than Bat's Echo

    private Position targetPosition;

    public FlareAbility() {
        this(null);
    }

    public FlareAbility(Position targetPosition) {
        this.targetPosition = targetPosition;
    }

    public Position getTargetPosition() {
        return targetPosition;
    }

    public void setTargetPosition(Position targetPosition) {
        this.targetPosition = targetPosition;
    }

    @Override
    public void execute(GameBoard board, Parasite parasite, Host host) {
        if (!canExecute(host) || board == null) {
            return;
        }

        Floor floor = board.getCurrentFloor();
        if (floor == null) {
            return;
        }

        // Default target if none set: host's current position
        Position center = (targetPosition != null) ? targetPosition : host.getPosition();
        if (center == null) {
            return;
        }

        List<Position> area = getRevealedArea(center, floor);
        for (Position p : area) {
            Tile tile = floor.getTile(p);
            if (tile != null) {
                tile.setVerified(true);
            }
        }

        host.triggerCooldown();
    }

    /**
     * Calculates the 3x3 area of positions illuminated by the flare.
     *
     * @param center target epicenter
     * @param floor  floor bounds
     * @return unmodifiable list of in-bounds illuminated positions
     */
    public List<Position> getRevealedArea(Position center, Floor floor) {
        if (center == null || floor == null) {
            return Collections.emptyList();
        }

        List<Position> area = new ArrayList<>(9);
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dy = -RADIUS; dy <= RADIUS; dy++) {
                Position pos = new Position(center.getX() + dx, center.getY() + dy);
                if (floor.inBounds(pos)) {
                    area.add(pos);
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
