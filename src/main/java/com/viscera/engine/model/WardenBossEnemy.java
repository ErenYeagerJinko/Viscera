package com.viscera.engine.model;

import java.io.Serial;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The Warden: Floor 6 Final Boss.
 * Base HP: 60, Power: 8, Detection Radius: 10.
 * Operates across 3 distinct phases driven by HP thresholds:
 * - Phase 1 (60-41 HP): Standard assault, periodic crawler add summons.
 * - Phase 2 (40-21 HP): Kinetic suppression zones cast over 3x3 tiles.
 * - Phase 3 (20-1 HP): Enraged frenzy with augmented attack power.
 */
public class WardenBossEnemy extends Enemy {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final int BASE_HP = 120;
    public static final int BASE_POWER = 8;
    public static final int BASE_DETECTION_RADIUS = 10;
    public static final int BUDGET_COST = 150;

    public static final int PHASE_1_THRESHOLD = 80;
    public static final int PHASE_2_THRESHOLD = 40;
    public static final int ADD_SPAWN_INTERVAL = 5; // turns between summoning minion reinforcements

    private int currentPhase;
    private int turnsUntilAddSpawn;
    private final List<Position> suppressionZones;

    public WardenBossEnemy(Position pos) {
        this("warden_boss", pos);
    }

    public WardenBossEnemy(String id, Position pos) {
        super(id, "The Warden", pos, BASE_HP, BASE_POWER, BASE_DETECTION_RADIUS, BUDGET_COST, BOSS_ATTACK_RANGE);
        this.currentPhase = 1;
        this.turnsUntilAddSpawn = ADD_SPAWN_INTERVAL;
        this.suppressionZones = new ArrayList<>();
    }

    public int getCurrentPhase() {
        return currentPhase;
    }

    public int getTurnsUntilAddSpawn() {
        return turnsUntilAddSpawn;
    }

    public void setTurnsUntilAddSpawn(int turnsUntilAddSpawn) {
        this.turnsUntilAddSpawn = Math.max(0, turnsUntilAddSpawn);
    }

    public void decrementAddSpawnTimer() {
        if (turnsUntilAddSpawn > 0) {
            turnsUntilAddSpawn--;
        }
    }

    public void resetAddSpawnTimer() {
        this.turnsUntilAddSpawn = ADD_SPAWN_INTERVAL;
    }

    public boolean canSpawnAdds() {
        return turnsUntilAddSpawn == 0 && alive;
    }

    public List<Position> getSuppressionZones() {
        return Collections.unmodifiableList(suppressionZones);
    }

    public void setSuppressionZones(List<Position> zones) {
        this.suppressionZones.clear();
        if (zones != null) {
            this.suppressionZones.addAll(zones);
        }
    }

    public void addSuppressionZone(Position pos) {
        if (pos != null && !suppressionZones.contains(pos)) {
            suppressionZones.add(pos);
        }
    }

    public void clearSuppressionZones() {
        suppressionZones.clear();
    }

    private void updatePhase() {
        if (currentHp > PHASE_1_THRESHOLD) {
            currentPhase = 1;
        } else if (currentHp > PHASE_2_THRESHOLD) {
            currentPhase = 2;
        } else {
            currentPhase = 3;
            // Phase 3 frenzy power boost
            this.attackPower = BASE_POWER + 4;
        }
    }

    @Override
    public void takeDamage(int amount) {
        super.takeDamage(amount);
        updatePhase();
    }

    @Override
    public void heal(int amount) {
        super.heal(amount);
        updatePhase();
    }

    @Override
    public boolean canActThisTurn(int turnCount) {
        return alive;
    }
}
