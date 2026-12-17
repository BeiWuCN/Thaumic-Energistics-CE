package com.beiwu.thaumicenergisticsce.mixin;

import com.beiwu.thaumicenergisticsce.integration.ae2.EssentiaRemoval;

import com.beiwu.thaumicenergisticsce.integration.ae2.bus.EssentiaBusBuffer;

import appeng.api.networking.IGridNode;
import appeng.api.networking.ticking.TickRateModulation;
import appeng.api.networking.ticking.TickingRequest;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.IPartItem;
import appeng.api.storage.MEStorage;
import appeng.parts.automation.UpgradeablePart;
import appeng.parts.storagebus.StorageBusPart;
import com.beiwu.thaumicenergisticsce.config.ThEConfig;
import com.beiwu.thaumicenergisticsce.integration.ae2.bus.EssentiaBusAccess;
import com.beiwu.thaumicenergisticsce.integration.ae2.bus.EssentiaBusStorage;
import com.beiwu.thaumicenergisticsce.integration.ae2.bus.EssentiaCraftPull;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = StorageBusPart.class, remap = false)
public abstract class StorageBusEssentiaMixin extends UpgradeablePart {
    @Unique
    private ItemStack tce$legacyUpgrade = ItemStack.EMPTY;

    @Unique
    private final EssentiaBusBuffer tce$pending = new EssentiaBusBuffer(() -> {
        if (getHost() != null) getHost().markForSave();
    });

    protected StorageBusEssentiaMixin(IPartItem<?> item) {
        super(item);
    }

    @Inject(method = "readFromNBT", at = @At("TAIL"))
    private void tce$readLegacyUpgrade(CompoundTag input, HolderLookup.Provider registries, CallbackInfo callback) {
        tce$pending.read(input, registries);
        tce$legacyUpgrade = ItemStack.parseOptional(registries, input.getCompound("tceLegacyUpgrade"));
        if (tce$legacyUpgrade.isEmpty()) {
            for (var value : input.getList("upgrades", Tag.TAG_COMPOUND)) {
                CompoundTag entry = (CompoundTag) value;
                if (entry.getInt("Slot") == 5) {
                    tce$legacyUpgrade = ItemStack.parseOptional(registries, entry);
                    break;
                }
            }
        }
        tce$restoreLegacyUpgrade();
    }

    @Inject(method = "writeToNBT", at = @At("TAIL"))
    private void tce$writeLegacyUpgrade(CompoundTag output, HolderLookup.Provider registries, CallbackInfo callback) {
        if (!tce$pending.isEmpty()) tce$pending.write(output, registries);
        if (!tce$legacyUpgrade.isEmpty()) output.put("tceLegacyUpgrade", tce$legacyUpgrade.save(registries));
    }

    @Inject(method = "upgradesChanged", at = @At("TAIL"))
    private void tce$restoreAfterRemoval(CallbackInfo callback) {
        tce$restoreLegacyUpgrade();
    }

    @Unique
    private void tce$restoreLegacyUpgrade() {
        if (tce$legacyUpgrade == null || tce$legacyUpgrade.isEmpty()) {
            return;
        }
        ItemStack pending = tce$legacyUpgrade;
        int originalCount = pending.getCount();
        tce$legacyUpgrade = ItemStack.EMPTY;
        for (int slot = 0; slot < getUpgrades().size() && !pending.isEmpty(); slot++) {
            pending = getUpgrades().insertItem(slot, pending, false);
        }
        tce$legacyUpgrade = pending;
        if (pending.getCount() < originalCount) {
            getUpgrades().sendChangeNotification(0);
        }
    }

    @Override
    public void addAdditionalDrops(List<ItemStack> drops, boolean wrenched) {
        super.addAdditionalDrops(drops, wrenched);
        var held = tce$pending.held();
        if (held != null && getLevel() instanceof ServerLevel
                && held.what() instanceof com.beiwu.thaumicenergisticsce.integration.ae2.AEssentiaKey key) {
            tce$pending.clear();
            EssentiaRemoval.release(getBlockEntity(), getMainNode().getNode(), IActionSource.ofMachine(this),
                    key, held.amount());
        }
        if (!tce$legacyUpgrade.isEmpty()) {
            drops.add(tce$legacyUpgrade.copy());
        }
    }

    @Override
    public void clearContent() {
        tce$legacyUpgrade = ItemStack.EMPTY;
        tce$pending.clear();
        super.clearContent();
    }

    @Inject(method = "tickingRequest", at = @At("HEAD"))
    private void tce$pullWaitingEssentia(IGridNode node, int ticksSinceLastCall,
            CallbackInfoReturnable<TickRateModulation> callback) {
        if (!(getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!tce$pending.isEmpty()) {
            if (node.isActive()) {
                tce$pending.returnToNetwork(node.getGrid().getStorageService().getInventory(), IActionSource.ofMachine(this));
            }
            return;
        }
        if (!EssentiaBusAccess.enabled(this) || !ThEConfig.BUS_CRAFT_PULL.get()) {
            return;
        }
        var blockEntity = getBlockEntity();
        if (blockEntity == null || blockEntity.isRemoved()) {
            return;
        }
        EssentiaCraftPull.pull(serverLevel, blockEntity.getBlockPos().relative(getSide()),
                getSide().getOpposite(), node, ((StorageBusPart) (Object) this).getInternalHandler(), tce$pending);
    }

    @Inject(method = "tickingRequest", at = @At("RETURN"), cancellable = true)
    private void tce$retryPending(IGridNode node, int ticks, CallbackInfoReturnable<TickRateModulation> callback) {
        if (!tce$pending.isEmpty() && callback.getReturnValue() == TickRateModulation.SLEEP) {
            callback.setReturnValue(TickRateModulation.SLOWER);
        }
    }

    @Inject(method = "getTickingRequest", at = @At("RETURN"), cancellable = true)
    private void tce$wakePending(IGridNode node, CallbackInfoReturnable<TickingRequest> callback) {
        if (tce$pending != null && !tce$pending.isEmpty()) {
            callback.setReturnValue(EssentiaBusAccess.wakeForRecovery(callback.getReturnValue()));
        }
    }

    @ModifyArg(method = "mountInventories", at = @At(value = "INVOKE",
            target = "Lappeng/api/storage/IStorageMounts;mount(Lappeng/api/storage/MEStorage;I)V"), index = 0)
    private MEStorage tce$gateMountedStorage(MEStorage inventory) {
        return new EssentiaBusStorage(inventory, (StorageBusPart) (Object) this);
    }
}
