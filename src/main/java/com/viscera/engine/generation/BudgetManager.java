package com.viscera.engine.generation;

import java.io.Serial;
import java.io.Serializable;

/**
 * Manages procedural point allocations for enemies and hazards per floor.
 * Budgets scale proportionally with floor depth according to GDD specifications:
 * - Threat Budget: 100 * floorNumber
 * - Hazard Budget: 50 * floorNumber
 */
public class BudgetManager implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final int THREAT_MULTIPLIER = 100;
    public static final int HAZARD_MULTIPLIER = 100;

    private final int floorNumber;
    private final int initialThreatBudget;
    private final int initialHazardBudget;
    private int remainingThreatBudget;
    private int remainingHazardBudget;

    public BudgetManager(int floorNumber) {
        this.floorNumber = Math.max(1, floorNumber);
        this.initialThreatBudget = this.floorNumber * THREAT_MULTIPLIER;
        this.initialHazardBudget = this.floorNumber * HAZARD_MULTIPLIER;
        this.remainingThreatBudget = this.initialThreatBudget;
        this.remainingHazardBudget = this.initialHazardBudget;
    }

    public int getFloorNumber() {
        return floorNumber;
    }

    public int getInitialThreatBudget() {
        return initialThreatBudget;
    }

    public int getInitialHazardBudget() {
        return initialHazardBudget;
    }

    public int getRemainingThreatBudget() {
        return remainingThreatBudget;
    }

    public int getRemainingHazardBudget() {
        return remainingHazardBudget;
    }

    public boolean canAffordEnemy(int cost) {
        return cost > 0 && cost <= remainingThreatBudget;
    }

    public void spendEnemyBudget(int cost) {
        if (cost <= 0) {
            return;
        }
        if (!canAffordEnemy(cost)) {
            throw new IllegalStateException("Insufficient threat budget to spend " + cost +
                    " (remaining: " + remainingThreatBudget + ")");
        }
        this.remainingThreatBudget -= cost;
    }

    public boolean canAffordHazard(int cost) {
        return cost > 0 && cost <= remainingHazardBudget;
    }

    public void spendHazardBudget(int cost) {
        if (cost <= 0) {
            return;
        }
        if (!canAffordHazard(cost)) {
            throw new IllegalStateException("Insufficient hazard budget to spend " + cost +
                    " (remaining: " + remainingHazardBudget + ")");
        }
        this.remainingHazardBudget -= cost;
    }

    public void reset() {
        this.remainingThreatBudget = this.initialThreatBudget;
        this.remainingHazardBudget = this.initialHazardBudget;
    }
}
