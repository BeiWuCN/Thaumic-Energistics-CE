package com.beiwu.thaumicenergistics_ce.mixin;

import appeng.menu.AEBaseMenu;
import appeng.menu.SlotSemantics;
import appeng.menu.implementations.PatternProviderMenu;
import com.beiwu.thaumicenergistics_ce.integration.ae2.patternprovider.EssentiaProviderMenuState;
import com.beiwu.thaumicenergistics_ce.registry.TECEItems;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AEBaseMenu.class, remap = false)
abstract class PatternProviderSlotValidationMixin {
    @Inject(method = "isValidForSlot", at = @At("HEAD"), cancellable = true)
    private void tece$validateEssentiaCardSlot(Slot slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof PatternProviderMenu menu
                && (Object) menu instanceof EssentiaProviderMenuState state
                && menu.getSlots(SlotSemantics.UPGRADE).contains(slot)
                && stack.is(TECEItems.ESSENTIA_ACCESS_CARD.get()) && !state.isEssentiaCardSlot(slot)) {
            cir.setReturnValue(false);
        }
    }
    @Inject(method = "isValidQuickMoveDestination", at = @At("HEAD"), cancellable = true)
    private void tece$quickMoveEssentiaCard(Slot slot, ItemStack stack, boolean fromPlayerSide,
            CallbackInfoReturnable<Boolean> cir) {
        if (fromPlayerSide && (Object) this instanceof PatternProviderMenu menu
                && (Object) menu instanceof EssentiaProviderMenuState state
                && stack.is(TECEItems.ESSENTIA_ACCESS_CARD.get()) && !state.isEssentiaCardSlot(slot)) {
            cir.setReturnValue(false);
        }
    }
}
