package com.beiwu.thaumicenergisticsce;

import net.minecraft.resources.ResourceLocation;

/**
 * Thaumic Energistics 的中心标识符。旧版本用 LEGACY_MODID，老存档里的注册名靠别名接回新 id。
 */
public final class ThEIds {
    public static final String MODID = "thaumicenergisticsce";

    public static final String LEGACY_MODID = "thaumicenergistics_ce";

    public static final String THAUMATURGE = "thaumaturge";

    public static final String AE2 = "ae2";

    private ThEIds() {}

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    public static ResourceLocation legacyId(String path) {
        return ResourceLocation.fromNamespaceAndPath(LEGACY_MODID, path);
    }

    public static ResourceLocation thaumaturge(String path) {
        return ResourceLocation.fromNamespaceAndPath(THAUMATURGE, path);
    }
}
