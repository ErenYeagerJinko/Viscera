package com.viscera.engine.model;

/**
 * Categorization of ancient bio-mechanical relics discoverable during a run.
 * Each relic confers unique passive modifiers or active advantages to the parasite.
 */
public enum RelicType {
    IRON_PLATING(
            "Iron Plating",
            "Reinforced exoskeleton plates: -1 damage from every hit (minimum 1).",
            1
    ),
    SENSORY_WEB(
            "Sensory Web",
            "Verification radius +1.",
            1
    ),
    LIE_DETECTOR_OPTIC(
            "Lie Detector Optic",
            "Trust lost per caught lie is halved.",
            15
    ),
    PHANTOM_STRIDE(
            "Phantom Stride",
            "Phase-shifting membrane: enemy detection radius -1.",
            1
    ),
    VIRAL_SYMBIOSIS(
            "Viral Symbiosis",
            "Host life drain reduced by 1 every 3rd turn; possession strain -1.",
            1
    ),
    CHRONO_ANCHOR(
            "Chrono Anchor",
            "+1 recall per floor.",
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
