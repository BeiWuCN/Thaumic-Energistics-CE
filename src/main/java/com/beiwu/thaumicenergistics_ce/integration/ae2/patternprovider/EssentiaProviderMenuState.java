package com.beiwu.thaumicenergistics_ce.integration.ae2.patternprovider;

public interface EssentiaProviderMenuState {
    boolean essentiaSupportEnabled();

    default boolean isEssentiaCardSlot(net.minecraft.world.inventory.Slot slot) {
        return false;
    }
}
