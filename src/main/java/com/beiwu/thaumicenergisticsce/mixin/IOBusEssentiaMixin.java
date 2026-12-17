package com.beiwu.thaumicenergisticsce.mixin;

import com.beiwu.thaumicenergisticsce.compat.thaumaturge.TcAura;

import appeng.api.networking.IGridNode;
import appeng.api.networking.security.IActionSource;
import appeng.api.networking.ticking.TickRateModulation;
import appeng.api.networking.ticking.TickingRequest;
import appeng.api.parts.IPart;
import appeng.api.parts.IPartItem;
import appeng.parts.automation.ExportBusPart;
import appeng.parts.automation.IOBusPart;
import appeng.parts.automation.ImportBusPart;
import appeng.parts.automation.UpgradeablePart;
import com.beiwu.thaumicenergisticsce.integration.ae2.AEssentiaKeyType;
import com.beiwu.thaumicenergisticsce.integration.ae2.bus.EssentiaBusAccess;
import com.beiwu.thaumicenergisticsce.integration.ae2.bus.EssentiaBusBuffer;
import com.beiwu.thaumicenergisticsce.integration.ae2.bus.EssentiaBusHost;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = IOBusPart.class, remap = false)
public abstract class IOBusEssentiaMixin extends UpgradeablePart implements EssentiaBusHost {
    protected IOBusEssentiaMixin(IPartItem<?> item) {
        super(item);
    }

    @Unique
    private boolean tce$hadAccessCard;

    @Unique
    private EssentiaBusBuffer tce$recovery;

    @Shadow
    protected abstract int getOperationsPerTick();

    @Inject(method = "getUpgradeSlots", at = @At("RETURN"), cancellable = true)
    private void tce$accessCardSlot(CallbackInfoReturnable<Integer> callback) {
        Object self = this;
        if ((self instanceof ImportBusPart || self instanceof ExportBusPart)
                && EssentiaBusAccess.isBus(((IPart) self).getPartItem())) {
            callback.setReturnValue(Math.max(callback.getReturnValue(), EssentiaBusAccess.SLOT_COUNT));
        }
    }

    @Inject(method = "upgradesChanged", at = @At("TAIL"))
    private void tce$enableNewImportType(CallbackInfo callback) {
        Object self = this;
        if (self instanceof ImportBusPart bus) {
            boolean hasCard = EssentiaBusAccess.hasCard(bus);
            if (hasCard && !tce$hadAccessCard) {
                bus.getKeyTypeSelection().setEnabled(AEssentiaKeyType.INSTANCE, true);
            }
            tce$hadAccessCard = hasCard;
        }
    }

    @Inject(method = "readFromNBT", at = @At("TAIL"))
    private void tce$restoreInstalledCardState(CompoundTag input, HolderLookup.Provider registries, CallbackInfo callback) {
        tce$hadAccessCard = EssentiaBusAccess.hasCard(this);
    }

    @Override
    public EssentiaBusBuffer tce$recoveryBuffer() {
        if (tce$recovery == null) {
            tce$recovery = new EssentiaBusBuffer(() -> {
                var part = (IOBusPart) (Object) this;
                if (part.getHost() != null) {
                    part.getHost().markForSave();
                }
                part.getMainNode().ifPresent((grid, node) -> grid.getTickManager().alertDevice(node));
            });
        }
        return tce$recovery;
    }

    @Override
    public void addAdditionalDrops(java.util.List<net.minecraft.world.item.ItemStack> drops, boolean wrenched) {
        super.addAdditionalDrops(drops, wrenched);
        if (tce$recovery == null || !(getLevel() instanceof net.minecraft.server.level.ServerLevel server)) return;
        var node = getMainNode().getNode();
        if (node != null && node.isActive()) {
            var grid = node.getGrid();
            tce$recovery.retryPowerRefund(grid.getEnergyService());
            tce$recovery.returnToNetwork(grid.getStorageService().getInventory(),
                    IActionSource.ofMachine(this), Long.MAX_VALUE, grid.getEnergyService());
        }
        var held = tce$recovery.held();
        if (held != null) {
            tce$recovery.clear();
            TcAura.spillEssentia(server, getBlockEntity().getBlockPos(), held.amount());
        }
    }

    @Override
    public void clearContent() {
        super.clearContent();
        if (tce$recovery != null) {
            tce$recovery.clear();
        }
    }

    @Inject(method = "readFromNBT", at = @At("TAIL"))
    private void tce$readRecovery(CompoundTag input, HolderLookup.Provider registries, CallbackInfo callback) {
        tce$recoveryBuffer().read(input, registries);
    }

    @Inject(method = "writeToNBT", at = @At("TAIL"))
    private void tce$writeRecovery(CompoundTag output, HolderLookup.Provider registries, CallbackInfo callback) {
        if (tce$recovery != null) {
            tce$recovery.write(output, registries);
        }
    }

    @Inject(method = "tickingRequest", at = @At("HEAD"), cancellable = true)
    private void tce$returnRecovery(IGridNode node, int elapsed,
            CallbackInfoReturnable<TickRateModulation> callback) {
        var part = (IOBusPart) (Object) this;
        if (tce$recovery != null && part.getMainNode().isActive()) {
            tce$recovery.retryPowerRefund(node.getGrid().getEnergyService());
        }
        if (tce$recovery != null && !tce$recovery.isEmpty() && part.getMainNode().isActive()) {
            long returned = tce$recovery.returnToNetwork(node.getGrid().getStorageService().getInventory(),
                    IActionSource.ofMachine(part),
                    (long) getOperationsPerTick() * EssentiaBusAccess.AMOUNT_PER_OPERATION,
                    node.getGrid().getEnergyService());
            callback.setReturnValue(returned > 0 ? TickRateModulation.FASTER : TickRateModulation.SLOWER);
        }
    }

    @Inject(method = "tickingRequest", at = @At("RETURN"), cancellable = true)
    private void tce$retryRecovery(IGridNode node, int elapsed,
            CallbackInfoReturnable<TickRateModulation> callback) {
        if (tce$recovery != null && tce$recovery.hasPendingRecovery()
                && callback.getReturnValue() == TickRateModulation.SLEEP) {
            callback.setReturnValue(TickRateModulation.SLOWER);
        }
    }

    @Inject(method = "getTickingRequest", at = @At("RETURN"), cancellable = true)
    private void tce$wakeLoadedRecovery(IGridNode node, CallbackInfoReturnable<TickingRequest> callback) {
        if (tce$recovery != null && tce$recovery.hasPendingRecovery()) {
            callback.setReturnValue(EssentiaBusAccess.wakeForRecovery(callback.getReturnValue()));
        }
    }
}
