package com.viscera.engine.pattern.decorator;

import com.viscera.engine.model.Host;
import com.viscera.engine.model.Relic;
import com.viscera.engine.model.RelicType;

import java.io.Serial;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Concrete Decorator pattern implementation modifying host combat attributes and survivability
 * based on active bio-mechanical relics (e.g. Iron Plating damage reduction, Viral Symbiosis drain mitigation).
 */
public class RelicStatDecorator extends StatModifierDecorator {
    @Serial
    private static final long serialVersionUID = 1L;

    public static final float LIE_DETECTOR_OPTIC_ACCURACY_BONUS = 0.10f;

    private final List<Relic> activeRelics;

    public RelicStatDecorator(StatCalculator wrapped) {
        this(wrapped, Collections.emptyList());
    }

    public RelicStatDecorator(StatCalculator wrapped, Relic relic) {
        this(wrapped, relic != null ? List.of(relic) : Collections.emptyList());
    }

    public RelicStatDecorator(StatCalculator wrapped, List<Relic> relics) {
        super(wrapped);
        this.activeRelics = (relics != null)
                ? new ArrayList<>(relics.stream().filter(Objects::nonNull).toList())
                : new ArrayList<>();
    }

    @Override
    public int calculateIncomingDamage(Host host, int incomingDamage) {
        int baseDamage = super.calculateIncomingDamage(host, incomingDamage);
        if (baseDamage <= 0) {
            return 0;
        }

        // Iron Plating reduces all incoming damage by 1 per plating relic
        long ironPlatingCount = activeRelics.stream()
                .filter(r -> r.getType() == RelicType.IRON_PLATING)
                .count();

        int mitigation = (int) ironPlatingCount;
        return Math.max(0, baseDamage - mitigation);
    }

    @Override
    public int calculateLifeDrain(Host host) {
        int baseDrain = super.calculateLifeDrain(host);

        // Viral Symbiosis reduces turn-based metabolic life drain by 1
        long viralSymbiosisCount = activeRelics.stream()
                .filter(r -> r.getType() == RelicType.VIRAL_SYMBIOSIS)
                .count();

        int reduction = (int) viralSymbiosisCount;
        return Math.max(0, baseDrain - reduction);
    }

    @Override
    public float calculateBeliefAccuracy(Host host) {
        float baseAccuracy = super.calculateBeliefAccuracy(host);

        // Lie Detector Optic improves belief clarity (+10% accuracy)
        boolean hasOptic = activeRelics.stream()
                .anyMatch(r -> r.getType() == RelicType.LIE_DETECTOR_OPTIC);

        if (hasOptic) {
            return Math.clamp(baseAccuracy + LIE_DETECTOR_OPTIC_ACCURACY_BONUS, 0.0f, 1.0f);
        }
        return baseAccuracy;
    }

    public List<Relic> getActiveRelics() {
        return Collections.unmodifiableList(activeRelics);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        RelicStatDecorator that = (RelicStatDecorator) o;
        return Objects.equals(wrapped, that.wrapped) &&
                Objects.equals(activeRelics, that.activeRelics);
    }

    @Override
    public int hashCode() {
        return Objects.hash(wrapped, activeRelics);
    }

    @Override
    public String toString() {
        return "RelicStatDecorator{activeRelics=" + activeRelics.size() + ", wrapped=" + wrapped + "}";
    }
}
