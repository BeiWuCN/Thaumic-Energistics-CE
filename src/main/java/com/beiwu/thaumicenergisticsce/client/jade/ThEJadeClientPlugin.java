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
/**
 * 客户端半边，对应 {@link com.beiwu.thaumicenergisticsce.integration.jade.ThEJadePlugin}：它的四个组件。
 * 做成第二个插件，不在第一个上挂方法：[IWailaClientRegistration] 携带的是 [Screen]；
 * 每个组件上报的 UID 与服务端数据半边（在 [integration.jade] 里）相同。
 * Jade 会在两侧问每个 [@WailaPlugin]，客户端只问客户端半边。
 */
@WailaPlugin
public class ThEJadeClientPlugin implements IWailaPlugin {

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        // AE2 的模组名 provider 用 List.set 换掉占位文本，Jade 的缓存宽度还是占位符的，
        // 名字就被画出了提示框。收集完统一标脏，让 Jade 按实际文本重排。
        registration.addTooltipCollectedCallback((box, accessor) -> {
            if (box.getTooltip() instanceof snownee.jade.impl.Tooltip tooltip) {
                for (var line : tooltip.lines) {
                    line.markDirty();
                }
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
