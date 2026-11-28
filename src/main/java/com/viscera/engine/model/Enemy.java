package com.viscera.engine.model;

import java.io.Serial;

public abstract class Enemy extends Entity {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final int DEFAULT_ATTACK_RANGE = 3;
    public static final int BOSS_ATTACK_RANGE = 7;
    public static final int ABILITY_COOLDOWN_TURNS = 3;

    protected int attackPower;
    protected int detectionRadius;
    protected int budgetCost;
    protected int attackRange;
    protected int abilityCooldownRemaining;
    protected Position telegraphedMove;
    protected Position telegraphedAttackTile;
    protected boolean alerted;
    protected int alertTurnsRemaining;

    public Enemy(String id, String name, Position position, int maxHp,
                 int attackPower, int detectionRadius, int budgetCost) {
        this(id, name, position, maxHp, attackPower, detectionRadius, budgetCost, DEFAULT_ATTACK_RANGE);
    }

    public Enemy(String id, String name, Position position, int maxHp,
                 int attackPower, int detectionRadius, int budgetCost, int attackRange) {
        super(id, name, position, maxHp);
        this.attackPower = Math.max(0, attackPower);
        this.detectionRadius = Math.max(0, detectionRadius);
        this.budgetCost = Math.max(0, budgetCost);
        this.attackRange = Math.max(1, attackRange);
        this.abilityCooldownRemaining = 0;
        this.telegraphedMove = null;
        this.telegraphedAttackTile = null;
        this.alerted = false;
        this.alertTurnsRemaining = 0;
    }

    public int getAttackPower() {
        return attackPower;
    }

    public void setAttackPower(int attackPower) {
        this.attackPower = attackPower;
    }

    public int getDetectionRadius() {
        return detectionRadius;
    }

    public void setDetectionRadius(int detectionRadius) {
        this.detectionRadius = detectionRadius;
    }

    public int getBudgetCost() {
        return budgetCost;
    }

    public int getAttackRange() {
        return attackRange;
    }

    public void setAttackRange(int attackRange) {
        this.attackRange = Math.max(1, attackRange);
    }

    public int getAbilityCooldownRemaining() {
        return abilityCooldownRemaining;
    }

    public boolean canUseAbilityThisTurn() {
        return abilityCooldownRemaining == 0;
    }

    public void triggerAbilityCooldown() {
        this.abilityCooldownRemaining = ABILITY_COOLDOWN_TURNS;
    }

    public void decrementAbilityCooldown() {
        if (abilityCooldownRemaining > 0) {
            abilityCooldownRemaining--;
        }
    }

    public Position getTelegraphedMove() {
        return telegraphedMove;
    }

    public void setTelegraphedMove(Position telegraphedMove) {
        this.telegraphedMove = telegraphedMove;
    }

    public Position getTelegraphedAttackTile() {
        return telegraphedAttackTile;
    }

    public void setTelegraphedAttackTile(Position telegraphedAttackTile) {
        this.telegraphedAttackTile = telegraphedAttackTile;
    }

    public void clearTelegraph() {
        this.telegraphedMove = null;
        this.telegraphedAttackTile = null;
    }

    public boolean isTelegraphActive() {
        return telegraphedMove != null || telegraphedAttackTile != null;
    }

    public boolean isAlerted() {
        return alerted;
    }

    public void setAlerted(boolean alerted) {
        this.alerted = alerted;
    }

    public int getAlertTurnsRemaining() {
        return alertTurnsRemaining;
    }

    public void setAlertTurnsRemaining(int alertTurnsRemaining) {
        this.alertTurnsRemaining = alertTurnsRemaining;
    }

    public void decrementAlertTurns() {
        if (alertTurnsRemaining > 0) {
            alertTurnsRemaining--;
            if (alertTurnsRemaining == 0) {
                this.alerted = false;
            }
        }
    }

    public abstract boolean canActThisTurn(int turnCount);
}
