package com.beiwu.thaumicenergisticsce.mixin;
import com.beiwu.thaumicenergisticsce.config.ThEConfig;

import appeng.helpers.patternprovider.PatternProviderLogicHost;
import appeng.menu.implementations.PatternProviderMenu;
import appeng.menu.slot.AppEngSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.beiwu.thaumicenergisticsce.integration.ae2.patternprovider.EssentiaPatternProvider;
import com.beiwu.thaumicenergisticsce.registry.TECEItems;

@Mixin(value = AppEngSlot.class, remap = false)
public abstract class PatternProviderCardSlotMixin {
    @org.spongepowered.asm.mixin.Shadow
    protected abstract appeng.menu.AEBaseMenu getMenu();
    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void tce$dedicatedSlot(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        var slot = (AppEngSlot) (Object) this;
        if (!stack.is(TECEItems.ESSENTIA_ACCESS_CARD.get())) return;
        if (getMenu() instanceof com.beiwu.thaumicenergisticsce.menu.MenuArcaneCraftingTerminal arcane
                && arcane.getSlots(appeng.menu.SlotSemantics.UPGRADE).contains(slot)
                && !com.beiwu.thaumicenergisticsce.config.ThEConfig.ARCANE_ESSENTIA_ACCESS.get()) {
            cir.setReturnValue(false);
            return;
        }
        if (getMenu() instanceof PatternProviderMenu menu
                && menu.getSlots(appeng.menu.SlotSemantics.UPGRADE).contains(slot)
                && menu.getTarget() instanceof PatternProviderLogicHost host
                && slot.getInventory() != ((EssentiaPatternProvider) host.getLogic()).essentiaCardInventory()) {
            cir.setReturnValue(false);
        }
    }
}
