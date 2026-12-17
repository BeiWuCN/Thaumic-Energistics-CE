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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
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
    private void tce$readLegacyUpgrade(ValueInput input, CallbackInfo callback) {
        tce$pending.read(input);
        tce$legacyUpgrade = input.read("tceLegacyUpgrade", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        if (tce$legacyUpgrade.isEmpty()) {
            for (var entry : input.childrenListOrEmpty("upgrades")) {
                if (entry.getIntOr("Slot", 0) == 5) {
                    tce$legacyUpgrade = entry.read(ItemStack.MAP_CODEC).orElse(ItemStack.EMPTY);
                    break;
                }
            }
        }
        tce$restoreLegacyUpgrade();
    }

    @Inject(method = "writeToNBT", at = @At("TAIL"))
    private void tce$writeLegacyUpgrade(ValueOutput output, CallbackInfo callback) {
        if (!tce$pending.isEmpty()) tce$pending.write(output);
        if (!tce$legacyUpgrade.isEmpty()) {
            output.store("tceLegacyUpgrade", ItemStack.CODEC, tce$legacyUpgrade);
        }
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
