package com.beiwu.thaumicenergistics_ce.recipe.infusion;

public record InfusionRisk(int base, int altar, boolean shortages, float stability) {

    public static final InfusionRisk NONE = new InfusionRisk(0, 0, false, 25.0F);

    public static final int CAP = 25;

    public static final int SHORTAGE_TIER = 4;

    public static final int MAX_TIER = 5;
    public static final int MAX_RECIPE_TIER = 6;

    /** Thaumaturge's JEI recipe category groups base instability in pairs. */
    public int recipeTier() {
        return 1 + Math.max(0, Math.min(MAX_RECIPE_TIER - 1, base / 2));
    }

    /** The live matrix stability tiers used by Thaumaturge. */
    public static int stabilityTier(float stability) {
        if (stability > 12.5F) return 1;
        if (stability >= 0.0F) return 2;
        if (stability > -25.0F) return 3;
        return 4;
    }

    public int instability() {
        return Math.min(CAP, Math.max(0, base) + Math.max(0, altar));
    }

    public int tier() {
        int tier = liveRiskTier(stability);
        return shortages ? Math.max(tier, SHORTAGE_TIER) : tier;
    }

    public static int liveRiskTier(float stability) {
        if (stability > 20.0F) return 1;
        if (stability > 12.5F) return 2;
        return stabilityTier(stability) + 1;
    }
}
