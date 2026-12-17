package com.beiwu.thaumicenergisticsce.integration.jade;

import appeng.api.integrations.igtooltip.BaseClassRegistration;
import appeng.api.integrations.igtooltip.ClientRegistration;
import appeng.api.integrations.igtooltip.CommonRegistration;
import appeng.api.integrations.igtooltip.PartTooltips;
import appeng.api.integrations.igtooltip.TooltipProvider;
import appeng.integration.modules.igtooltip.TooltipIds;
import appeng.integration.modules.igtooltip.blocks.GridNodeStateDataProvider;
import appeng.integration.modules.igtooltip.blocks.PowerStorageDataProvider;
import com.beiwu.thaumicenergisticsce.block.BlockAlchemyProvider;
import com.beiwu.thaumicenergisticsce.blockentity.alchemyprovider.BlockEntityAlchemyProvider;
import com.beiwu.thaumicenergisticsce.client.jade.FluxTransferTooltip;
import com.beiwu.thaumicenergisticsce.part.PartFluxTransferInterface;

public final class FluxTransferTooltipProvider implements TooltipProvider {

    @Override
    public void registerCommon(CommonRegistration registration) {
        PartTooltips.addServerData(PartFluxTransferInterface.class, FluxTransferStatusProvider.INSTANCE);
        registration.addBlockEntityData(TooltipIds.POWER_STORAGE, BlockEntityAlchemyProvider.class,
                new PowerStorageDataProvider());
        registration.addBlockEntityData(TooltipIds.GRID_NODE_STATE, BlockEntityAlchemyProvider.class,
                new GridNodeStateDataProvider());
    }

    @Override
    public void registerClient(ClientRegistration registration) {
        PartTooltips.addBody(PartFluxTransferInterface.class, FluxTransferTooltip.INSTANCE);
        registration.addBlockEntityBody(BlockEntityAlchemyProvider.class, BlockAlchemyProvider.class,
                TooltipIds.POWER_STORAGE, new PowerStorageDataProvider());
        registration.addBlockEntityBody(BlockEntityAlchemyProvider.class, BlockAlchemyProvider.class,
                TooltipIds.GRID_NODE_STATE, new GridNodeStateDataProvider());
    }

    @Override
    public void registerBlockEntityBaseClasses(BaseClassRegistration registration) {
    }
}
