package com.beiwu.thaumicenergistics_ce.item;

import appeng.api.networking.IGrid;
import appeng.api.parts.IPartHost;
import appeng.items.materials.UpgradeCardItem;
import appeng.me.service.P2PService;
import appeng.util.Platform;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergistics_ce.part.PartVisInterface;

/**
 * 卡上只记一件事：绑定时抄下的 P2P 频率。
 * 找中继时按频率问本网络的 {@link P2PService}，中继搬走、换线、重连都还接得上；
 * 同一个频率下有多台时取第一台启用的，同频的另一台不会记混。
 * 这一版之前的卡记的是坐标，那些坐标不再被读取：旧卡需要重新绑定一次。
 */
public final class ItemVisConnectionCard extends UpgradeCardItem {

    /** 绑定瞬间抄下来的 P2P 频率；0 是 AE2 里「没配对」的取值，不占用。 */
    public static final String FREQUENCY_KEY = "VisRelayFrequency";

    public ItemVisConnectionCard(Properties properties) {
        super(properties);
    }

    /**
     * 两态：没绑定只留一行灰的绑定提示；绑定过就只显示频率，
     * 值与 AE2 内存卡同一种写法——四位十六进制、逐位上色、加粗。
     */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> lines,
            net.minecraft.world.item.TooltipFlag flags) {
        super.appendHoverText(stack, context, lines, flags);
        CompoundTag tag = tagOf(stack);
        if (tag == null || !tag.contains(FREQUENCY_KEY)) {
            lines.add(Component.translatable("item.thaumicenergistics_ce.vis_connection_card.bind_hint")
                    .withStyle(ChatFormatting.GRAY));
            return;
        }
        short frequency = tag.getShort(FREQUENCY_KEY);
        lines.add(Component.translatable("item.thaumicenergistics_ce.vis_connection_card.binding",
                frequency == 0
                        ? Component.translatable(
                                "item.thaumicenergistics_ce.vis_connection_card.binding.unknown")
                        : Platform.p2p().toColoredHexString(frequency).withStyle(ChatFormatting.BOLD))
                .withStyle(ChatFormatting.GRAY));
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        var player = context.getPlayer();
        if (player != null && player.isShiftKeyDown()
                && context.getLevel().getBlockEntity(context.getClickedPos()) instanceof IPartHost host) {
            var selected = host.selectPartWorld(context.getClickLocation());
            if (selected.part instanceof PartVisInterface relay) {
                if (!relay.isOutput()) {
                    if (!context.getLevel().isClientSide()) {
                        player.displayClientMessage(Component.translatable("item.thaumicenergistics_ce.vis_connection_card.output_required"), true);
                    }
                    return InteractionResult.FAIL;
                }
                if (!context.getLevel().isClientSide()) {
                    bind(stack, relay.getFrequency());
                    player.displayClientMessage(Component.translatable("item.thaumicenergistics_ce.vis_connection_card.bound",
                            relay.getFrequency() == 0
                                    ? Component.translatable(
                                            "item.thaumicenergistics_ce.vis_connection_card.binding.unknown")
                                    : Platform.p2p().toColoredHexString(relay.getFrequency())), true);
                }
                return InteractionResult.SUCCESS;
            }
        }
        return super.onItemUseFirst(stack, context);
    }

    public static void bind(ItemStack stack, short frequency) {
        CompoundTag tag = tagOf(stack);
        if (tag == null) {
            tag = new CompoundTag();
        }
        // 旧版本写的坐标键在这里一并清掉，免得日后有人读回来当成还有用。
        tag.remove("VisRelayDimension");
        tag.remove("VisRelayPosition");
        tag.remove("VisRelaySide");
        tag.putShort(FREQUENCY_KEY, frequency);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    /**
     * 找回可用的输出端。频率 0 表示没配对，无处可找。
     * 跨网的同频中继不算，「输入与输出必须同网」这条由 AE2 自己保证。
     */
    public static @Nullable PartVisInterface resolve(IGrid grid, ItemStack card) {
        CompoundTag tag = tagOf(card);
        if (tag == null || !tag.contains(FREQUENCY_KEY)) {
            return null;
        }
        short frequency = tag.getShort(FREQUENCY_KEY);
        if (frequency == 0) {
            return null;
        }
        return P2PService.get(grid).getOutputs(frequency, PartVisInterface.class)
                .filter(PartVisInterface::isActive)
                .findFirst()
                .orElse(null);
    }

    private static @Nullable CompoundTag tagOf(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? null : data.copyTag();
    }
}
