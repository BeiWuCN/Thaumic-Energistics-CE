package com.beiwu.thaumicenergistics_ce.mixin;

import appeng.api.networking.IGridNode;
import appeng.api.networking.ticking.TickRateModulation;
import appeng.api.parts.IPartItem;
import appeng.parts.automation.UpgradeablePart;
import appeng.parts.storagebus.StorageBusPart;
import com.beiwu.thaumicenergistics_ce.config.ThEConfig;
import com.beiwu.thaumicenergistics_ce.integration.ae2.bus.EssentiaBusAccess;
import com.beiwu.thaumicenergistics_ce.integration.ae2.bus.EssentiaCraftPull;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = StorageBusPart.class, remap = false)
public abstract class StorageBusCraftPullMixin extends UpgradeablePart {
    protected StorageBusCraftPullMixin(IPartItem<?> item) {
        super(item);
    }

    @Inject(method = "tickingRequest", at = @At("HEAD"))
    private void tce$pullWaitingEssentia(IGridNode node, int ticksSinceLastCall,
            CallbackInfoReturnable<TickRateModulation> callback) {
        if (!(getLevel() instanceof ServerLevel serverLevel)) {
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
                getSide().getOpposite(), node, ((StorageBusPart) (Object) this).getInternalHandler());
    }
}
