package com.beiwu.thaumicenergisticsce.integration.ae2.patternprovider;

import com.beiwu.thaumicenergisticsce.registry.TECEItems;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public interface EssentiaProviderMenuState {
    boolean essentiaSupportEnabled();

    default boolean isEssentiaCardSlot(Slot slot) {
        return false;
    }

    default boolean allowsCard(Slot slot, ItemStack stack) {
        return isEssentiaCardSlot(slot) || !stack.is(TECEItems.ESSENTIA_ACCESS_CARD.get());
    }
}
