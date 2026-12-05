package com.beiwu.thaumicenergistics_ce.mixin;

import appeng.api.integrations.igtooltip.ClientRegistration;
import appeng.api.integrations.igtooltip.CommonRegistration;
import appeng.integration.modules.igtooltip.TooltipIds;
import appeng.integration.modules.igtooltip.TooltipProviders;
import appeng.integration.modules.igtooltip.blocks.GridNodeStateDataProvider;
import appeng.integration.modules.igtooltip.blocks.PowerStorageDataProvider;
import com.beiwu.thaumicenergistics_ce.block.BlockAlchemyProvider;
import com.beiwu.thaumicenergistics_ce.blockentity.alchemyprovider.BlockEntityAlchemyProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = TooltipProviders.class, remap = false)
abstract class AlchemyProviderTooltipRegistrationMixin {
    @Inject(method = "loadCommon", at = @At("TAIL"))
    private static void tece$registerAlchemyProviderData(CommonRegistration registration, CallbackInfo ci) {
        registration.addBlockEntityData(TooltipIds.POWER_STORAGE, BlockEntityAlchemyProvider.class,
                new PowerStorageDataProvider());
        registration.addBlockEntityData(TooltipIds.GRID_NODE_STATE, BlockEntityAlchemyProvider.class,
                new GridNodeStateDataProvider());
    }

    @Inject(method = "loadClient", at = @At("TAIL"))
    private static void tece$registerAlchemyProviderTooltip(ClientRegistration registration, CallbackInfo ci) {
        registration.addBlockEntityBody(BlockEntityAlchemyProvider.class, BlockAlchemyProvider.class,
                TooltipIds.POWER_STORAGE, new PowerStorageDataProvider());
        registration.addBlockEntityBody(BlockEntityAlchemyProvider.class, BlockAlchemyProvider.class,
                TooltipIds.GRID_NODE_STATE, new GridNodeStateDataProvider());
    }
}
