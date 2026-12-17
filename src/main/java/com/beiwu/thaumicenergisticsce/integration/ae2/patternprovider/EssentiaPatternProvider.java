package com.beiwu.thaumicenergisticsce.integration.ae2.patternprovider;

import appeng.api.inventories.InternalInventory;
import com.beiwu.thaumicenergisticsce.config.ThEConfig;

public interface EssentiaPatternProvider {
    static boolean supportsNamespace(String namespace) {
        return switch (namespace) {
            case "ae2" -> ThEConfig.PATTERN_PROVIDER_AE2.get();
            case "extendedae" -> ThEConfig.PATTERN_PROVIDER_EXTENDED_AE.get();
            case "extendedae_plus" -> ThEConfig.PATTERN_PROVIDER_EXTENDED_AE_PLUS.get();
            case "advanced_ae" -> ThEConfig.PATTERN_PROVIDER_ADVANCED_AE.get();
            case "ae2lt" -> ThEConfig.PATTERN_PROVIDER_LIGHTNING.get();
            default -> false;
        };
    }

    default void bindEssentiaReturn(EssentiaReturnGate gate) {
        gate.setEssentiaGate(this::essentiaEnabled);
        gate.setEssentiaChangeListener(() -> ((EssentiaProviderReturn) essentiaReturnStorage()).inventoryChanged());
    }

    InternalInventory essentiaCardInventory();
    appeng.helpers.externalstorage.GenericStackInv essentiaBuffer();
    boolean essentiaEnabled();
    boolean essentiaSupportEnabled();
    com.leclowndu93150.thaumaturge.api.essentia.IEssentiaStorage essentiaReturnStorage();
}
