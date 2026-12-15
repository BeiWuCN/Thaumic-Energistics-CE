package com.beiwu.thaumicenergisticsce.integration.ae2.patternprovider;

public interface EssentiaProviderMenuState {
    boolean essentiaSupportEnabled();

    default boolean isEssentiaCardSlot(net.minecraft.world.inventory.Slot slot) {
        return false;
    }
}
