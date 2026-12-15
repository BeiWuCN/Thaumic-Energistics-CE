package com.beiwu.thaumicenergisticsce;

import net.minecraft.resources.Identifier;

public final class ThEIds {
    public static final String MODID = "thaumicenergisticsce";
    /** The id used before 2.7.6.9; registry aliases and player data migration still point at it. */
    public static final String LEGACY_MODID = "thaumicenergistics_ce";

    public static final String THAUMATURGE = "thaumaturge";

    public static final String AE2 = "ae2";

    private ThEIds() {}

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }

    public static Identifier legacyId(String path) {
        return Identifier.fromNamespaceAndPath(LEGACY_MODID, path);
    }

    public static Identifier thaumaturge(String path) {
        return Identifier.fromNamespaceAndPath(THAUMATURGE, path);
    }
}
