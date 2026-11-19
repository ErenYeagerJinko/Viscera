package com.viscera.engine.model;

import java.io.Serial;

/**
 * Base abstract class for environmental hazards.
 * Hazards exist on specific grid tiles and trigger effects when stepped on.
 * Many hazards mimic normal floor tiles until verified by player touch or proximity.
 */
public abstract class Hazard extends Entity {
    @Serial
    private static final long serialVersionUID = 1L;

    protected int damageOnContact;
    protected boolean hiddenUntilVerified;
    protected boolean triggered;

    public Hazard(String id, String name, Position pos, int maxHp, int damageOnContact, boolean hiddenUntilVerified) {
        super(id, name, pos, maxHp);
        this.damageOnContact = Math.max(0, damageOnContact);
        this.hiddenUntilVerified = hiddenUntilVerified;
        this.triggered = false;
    }

    public int getDamageOnContact() {
        return damageOnContact;
    }

    public void setDamageOnContact(int damageOnContact) {
        this.damageOnContact = Math.max(0, damageOnContact);
    }

    public boolean isHiddenUntilVerified() {
        return hiddenUntilVerified;
    }

    public void setHiddenUntilVerified(boolean hiddenUntilVerified) {
        this.hiddenUntilVerified = hiddenUntilVerified;
    }

    public boolean isTriggered() {
        return triggered;
    }

    public void setTriggered(boolean triggered) {
        this.triggered = triggered;
    }

    /**
     * Executes the hazard's unique behavior when an entity steps onto its tile.
     *
     * @param entity the entity stepping onto the hazard
     */
    public abstract void onEntityStep(Entity entity);
}
