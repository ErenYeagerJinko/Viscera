package com.viscera.engine.model;

import java.io.Serial;

public abstract class Host extends Entity {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final int EJECT_LIE_THRESHOLD = 2;

    protected int caughtLiesCount;
    protected int abilityCooldown;
    protected int cooldownRemaining;
    protected float beliefAccuracy;
    protected int lifeDrainPerTurn;
    protected int basicAttackDamage;
    protected int basicAttackRange;
    protected String drawbackDescription;
    protected int homeSectionIndex;
    protected String signatureAbilityName;
    protected String attackAbilityName;
    protected int attackAbilityCooldown;
    protected int attackAbilityCooldownRemaining;

    public Host(String id, String name, Position position, int maxHp,
                int lifeDrainPerTurn, int abilityCooldown, float beliefAccuracy,
                int basicAttackDamage, int basicAttackRange,
                String signatureAbilityName, String drawbackDescription) {
        super(id, name, position, maxHp);
        this.lifeDrainPerTurn = Math.max(1, lifeDrainPerTurn);
        this.abilityCooldown = Math.max(0, abilityCooldown);
        this.cooldownRemaining = 0;
        this.beliefAccuracy = Math.clamp(beliefAccuracy, 0.0f, 1.0f);
        this.basicAttackDamage = Math.max(0, basicAttackDamage);
        this.basicAttackRange = Math.max(1, basicAttackRange);
        this.signatureAbilityName = signatureAbilityName;
        this.drawbackDescription = drawbackDescription;
        this.caughtLiesCount = 0;
        this.homeSectionIndex = 0;
        this.attackAbilityName = null;
        this.attackAbilityCooldown = 0;
        this.attackAbilityCooldownRemaining = 0;
    }

    public int getCaughtLiesCount() {
        return caughtLiesCount;
    }

    public void incrementCaughtLies() {
        this.caughtLiesCount++;
    }

    public void resetCaughtLies() {
        this.caughtLiesCount = 0;
    }

    public void resetCooldowns() {
        this.cooldownRemaining = 0;
        this.attackAbilityCooldownRemaining = 0;
    }

    public boolean isEjectUnlocked() {
        return caughtLiesCount >= EJECT_LIE_THRESHOLD;
    }

    public int getAbilityCooldown() {
        return abilityCooldown;
    }

    public int getCooldownRemaining() {
        return cooldownRemaining;
    }

    public boolean isAbilityReady() {
        return cooldownRemaining == 0;
    }

    public void triggerCooldown() {
        this.cooldownRemaining = this.abilityCooldown;
    }

    public void decrementCooldown() {
        if (cooldownRemaining > 0) {
            cooldownRemaining--;
        }
        if (attackAbilityCooldownRemaining > 0) {
            attackAbilityCooldownRemaining--;
        }
    }

    public boolean isAttackAbilityReady() {
        return attackAbilityName != null && attackAbilityCooldownRemaining == 0;
    }

    public void triggerAttackAbilityCooldown() {
        this.attackAbilityCooldownRemaining = this.attackAbilityCooldown;
    }

    public float getBeliefAccuracy() {
        return beliefAccuracy;
    }

    public void setBeliefAccuracy(float accuracy) {
        this.beliefAccuracy = Math.clamp(accuracy, 0.0f, 1.0f);
    }

    public int getLifeDrainPerTurn() {
        return lifeDrainPerTurn;
    }

    public int getBasicAttackDamage() {
        return basicAttackDamage;
    }

    public int getBasicAttackRange() {
        return basicAttackRange;
    }

    public String getDrawbackDescription() {
        return drawbackDescription;
    }

    public int getHomeSectionIndex() {
        return homeSectionIndex;
    }

    public void setHomeSectionIndex(int homeSectionIndex) {
        this.homeSectionIndex = homeSectionIndex;
    }

    public String getSignatureAbilityName() {
        return signatureAbilityName;
    }

    public String getAttackAbilityName() {
        return attackAbilityName;
    }

    public void setAttackAbility(String name, int cooldown) {
        this.attackAbilityName = name;
        this.attackAbilityCooldown = cooldown;
        this.attackAbilityCooldownRemaining = 0;
    }

    public int getAttackAbilityCooldown() {
        return attackAbilityCooldown;
    }

    public int getAttackAbilityCooldownRemaining() {
        return attackAbilityCooldownRemaining;
    }

    public abstract void applyTurnDrain();
}
