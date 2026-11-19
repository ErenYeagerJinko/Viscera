package com.viscera.engine.model;

/**
 * Categorization of ancient bio-mechanical relics discoverable during a run.
 * Each relic confers unique passive modifiers or active advantages to the parasite.
 */
public enum RelicType {
    IRON_PLATING(
            "Iron Plating",
            "Reinforced exoskeleton plates reducing all incoming damage by 1.",
            1
    ),
    SENSORY_WEB(
            "Sensory Web",
            "Expands baseline terrain verification radius by 1 additional tile.",
            1
    ),
    LIE_DETECTOR_OPTIC(
            "Lie Detector Optic",
            "Neural optic overlay that highlights deceptive belief tiles with elevated suspicion.",
            15
    ),
    PHANTOM_STRIDE(
            "Phantom Stride",
            "Phase-shifting membrane that negates movement penalties across deep water hazards.",
            1
    ),
    VIRAL_SYMBIOSIS(
            "Viral Symbiosis",
            "Harmonizes parasite physiology with hosts, reducing turn-based life drain by 1.",
            1
    ),
    CHRONO_ANCHOR(
            "Chrono Anchor",
            "Anchors the temporal tether, granting +1 additional floor recall.",
            1
    );

    private final String displayName;
    private final String description;
    private final int defaultModifierValue;

    RelicType(String displayName, String description, int defaultModifierValue) {
        this.displayName = displayName;
        this.description = description;
        this.defaultModifierValue = defaultModifierValue;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public int getDefaultModifierValue() {
        return defaultModifierValue;
    }
}
