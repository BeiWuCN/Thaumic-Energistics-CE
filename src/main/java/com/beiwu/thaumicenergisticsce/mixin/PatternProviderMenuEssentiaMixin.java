package com.beiwu.thaumicenergisticsce.mixin;

import appeng.helpers.patternprovider.PatternProviderLogicHost;
import appeng.menu.AEBaseMenu;
import appeng.menu.SlotSemantics;
import appeng.menu.implementations.PatternProviderMenu;
import appeng.menu.slot.AppEngSlot;
import com.beiwu.thaumicenergisticsce.integration.ae2.patternprovider.EssentiaPatternProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PatternProviderMenu.class, priority = 900, remap = false)
public abstract class PatternProviderMenuEssentiaMixin extends AEBaseMenu
        implements com.beiwu.thaumicenergisticsce.integration.ae2.patternprovider.EssentiaProviderMenuState {
    @appeng.menu.guisync.GuiSync(11745)
    public boolean tce$essentiaSupportEnabled;

    @Override
    public boolean essentiaSupportEnabled() { return tce$essentiaSupportEnabled; }

    @Inject(method = "broadcastChanges", at = @At("HEAD"))
    private void tce$syncSupport(CallbackInfo ci) {
        if (!isClientSide() && getTarget() instanceof PatternProviderLogicHost host) {
            tce$essentiaSupportEnabled = ((EssentiaPatternProvider) host.getLogic()).essentiaSupportEnabled();
        }
    }

    @org.spongepowered.asm.mixin.Unique
    private net.minecraft.world.inventory.Slot tce$essentiaSlot;
    protected PatternProviderMenuEssentiaMixin(MenuType<?> type, int id, Inventory inv, Object host) {
        super(type, id, inv, host);
    }

    @Override
    public boolean isEssentiaCardSlot(net.minecraft.world.inventory.Slot slot) {
        return slot == tce$essentiaSlot;
    }

    @Override
    public boolean isValidForSlot(Slot slot, ItemStack stack) {
        if (getSlots(SlotSemantics.UPGRADE).contains(slot) && !allowsCard(slot, stack)) return false;
        return super.isValidForSlot(slot, stack);
    }

    @Override
    protected boolean isValidQuickMoveDestination(Slot slot, ItemStack stack, boolean fromPlayerSide) {
        if (fromPlayerSide && !allowsCard(slot, stack)) return false;
        return super.isValidQuickMoveDestination(slot, stack, fromPlayerSide);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void tce$slot(MenuType<?> type, int id, Inventory inv, PatternProviderLogicHost host, CallbackInfo ci) {
        if (!isClientSide()) {
            tce$essentiaSupportEnabled = ((EssentiaPatternProvider) host.getLogic()).essentiaSupportEnabled();
        }
        var slot = new AppEngSlot(((EssentiaPatternProvider) host.getLogic()).essentiaCardInventory(), 0);
        slot.setIcon(appeng.client.gui.Icon.BACKGROUND_UPGRADE);
        tce$essentiaSlot = addSlot(slot, SlotSemantics.UPGRADE);
    }
}
