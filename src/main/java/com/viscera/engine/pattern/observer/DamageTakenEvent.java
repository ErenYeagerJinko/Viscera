package com.viscera.engine.pattern.observer;

import com.viscera.engine.model.Entity;
import com.viscera.engine.model.Position;

import java.io.Serial;
import java.util.Objects;

/**
 * Event fired when any entity (player, host, or enemy) sustains damage
 * from combat strikes, hazards, or metabolic strain.
 */
public class DamageTakenEvent extends GameEvent {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final String EVENT_TYPE = "DAMAGE_TAKEN";

    private final String targetEntityId;
    private final String targetEntityName;
    private final int damageAmount;
    private final int remainingHp;
    private final Position position;
    private final String damageSource;

    public DamageTakenEvent(String targetEntityId, String targetEntityName, int damageAmount,
                            int remainingHp, Position position, String damageSource) {
        super(EVENT_TYPE, buildDescription(targetEntityName, damageAmount, damageSource));
        this.targetEntityId = Objects.requireNonNull(targetEntityId, "targetEntityId must not be null");
        this.targetEntityName = (targetEntityName != null) ? targetEntityName : "Entity";
        this.damageAmount = Math.max(0, damageAmount);
        this.remainingHp = remainingHp;
        this.position = position;
        this.damageSource = (damageSource != null) ? damageSource : "UNKNOWN";
    }

    public DamageTakenEvent(Entity target, int damageAmount, Position position, String damageSource) {
        this(
                Objects.requireNonNull(target, "target must not be null").getId(),
                target.getName(),
                damageAmount,
                target.getCurrentHp(),
                position != null ? position : target.getPosition(),
                damageSource
        );
    }

    private static String buildDescription(String name, int amount, String source) {
        return (name != null ? name : "Entity") + " sustained " + amount + " damage from " +
                (source != null ? source : "unknown source") + ".";
    }

    public String getTargetEntityId() {
        return targetEntityId;
    }

    public String getTargetEntityName() {
        return targetEntityName;
    }

    public int getDamageAmount() {
        return damageAmount;
    }

    public int getRemainingHp() {
        return remainingHp;
    }

    public Position getPosition() {
        return position;
    }

    public String getDamageSource() {
        return damageSource;
    }

    public boolean isFatal() {
        return remainingHp <= 0;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        DamageTakenEvent that = (DamageTakenEvent) o;
        return damageAmount == that.damageAmount &&
                remainingHp == that.remainingHp &&
                Objects.equals(targetEntityId, that.targetEntityId) &&
                Objects.equals(targetEntityName, that.targetEntityName) &&
                Objects.equals(position, that.position) &&
                Objects.equals(damageSource, that.damageSource);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), targetEntityId, targetEntityName, damageAmount, remainingHp, position, damageSource);
    }

    @Override
    public String toString() {
        return "DamageTakenEvent{" +
                "target='" + targetEntityName + '\'' +
                ", amount=" + damageAmount +
                ", remainingHp=" + remainingHp +
                ", pos=" + position +
                ", source='" + damageSource + '\'' +
                '}';
    }
}
