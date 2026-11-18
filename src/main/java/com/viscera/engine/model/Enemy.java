package com.viscera.engine.model;

import java.io.Serial;

public abstract class Enemy extends Entity {
    @Serial
    private static final long serialVersionUID = 1L;

    protected int attackPower;
    protected int detectionRadius;
    protected int budgetCost;
    protected Position telegraphedMove;
    protected Position telegraphedAttackTile;
    protected boolean alerted;
    protected int alertTurnsRemaining;

    public Enemy(String id, String name, Position position, int maxHp,
                 int attackPower, int detectionRadius, int budgetCost) {
        super(id, name, position, maxHp);
        this.attackPower = Math.max(0, attackPower);
        this.detectionRadius = Math.max(0, detectionRadius);
        this.budgetCost = Math.max(0, budgetCost);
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
