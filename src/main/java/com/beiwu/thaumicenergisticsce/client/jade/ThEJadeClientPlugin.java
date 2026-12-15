package com.beiwu.thaumicenergisticsce.client.jade;

import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import com.beiwu.thaumicenergisticsce.block.BlockAlchemyProvider;
import com.beiwu.thaumicenergisticsce.block.BlockAlchemyProviderConnection;
import com.beiwu.thaumicenergisticsce.block.BlockArcaneAssembler;
import com.beiwu.thaumicenergisticsce.block.BlockEssentiaVibrationChamber;
import com.beiwu.thaumicenergisticsce.block.BlockGachaBox;
import com.beiwu.thaumicenergisticsce.block.BlockOccultMonitor;
import com.beiwu.thaumicenergisticsce.block.BlockInfusionProvider;
@WailaPlugin
public class ThEJadeClientPlugin implements IWailaPlugin {

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        // AE2 的模组名 provider 会改行内元素，收完 tooltip 后标脏让 Jade 重新排版。
        registration.addTooltipCollectedCallback((box, accessor) -> {
            if (box.getTooltip() instanceof snownee.jade.impl.Tooltip tooltip) {
                tooltip.isDirty = true;
            }
        });
        registration.addRayTraceCallback((hit, accessor, original) -> {
            if (accessor instanceof snownee.jade.api.BlockAccessor block
                    && block.getBlockState().getBlock() instanceof com.beiwu.thaumicenergisticsce.block.BlockGachaBoxSpace) {
                var pos = block.getPosition().below();
                var state = block.getLevel().getBlockState(pos);
                if (state.getBlock() instanceof BlockGachaBox) {
                    var target = block.getHitResult();
                    return registration.blockAccessor().from(block)
                            .hit(new net.minecraft.world.phys.BlockHitResult(target.getLocation(),
                                    target.getDirection(), pos, target.isInside()))
                            .blockState(state).blockEntity(block.getLevel().getBlockEntity(pos)).build();
                }
            }
            return accessor;
        });
        registration.registerBlockComponent(ArcaneAssemblerTooltip.INSTANCE, BlockArcaneAssembler.class);
        registration.registerBlockComponent(
                VibrationChamberProvider.INSTANCE, BlockEssentiaVibrationChamber.class);
        registration.registerBlockComponent(
                OccultMonitorTooltip.INSTANCE, BlockOccultMonitor.class);
        registration.registerBlockComponent(
                InfusionProviderTooltip.INSTANCE, BlockInfusionProvider.class);
        registration.registerBlockComponent(
                AlchemyProviderTooltip.INSTANCE, BlockAlchemyProvider.class);
        registration.registerBlockComponent(
                AlchemyReceiverTooltip.INSTANCE, BlockAlchemyProviderConnection.class);
        registration.registerBlockComponent(GachaBoxTooltip.INSTANCE, BlockGachaBox.class);
    }
}
