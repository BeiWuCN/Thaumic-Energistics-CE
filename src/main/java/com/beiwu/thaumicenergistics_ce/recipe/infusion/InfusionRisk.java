package com.beiwu.thaumicenergistics_ce.recipe.infusion;

/**
 * 一次注魔有多危险：0 到 {@link #CAP} 之间的一个数，以及它落入的五个档位之一。
 * @param base 配方自身的不稳定度
 * @param altar 祭坛周边额外增加的量，以摆错位置的方块计
 * @param shortages 仪式是否正在等它够不到的源质
 * @param stability 祭坛此刻自己报的稳定度，也就是护目镜显示的值
 */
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

    /**
     * 风险落在五个档位中的哪一档，1（几乎没什么）到 {@link #MAX_TIER}。
     * 按 Thaumaturge 自己的阈值 12.5、0、-25 读祭坛稳定度，再以 20 为间隔切成五档。
     */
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
