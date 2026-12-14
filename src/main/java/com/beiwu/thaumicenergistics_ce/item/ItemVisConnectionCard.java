package com.beiwu.thaumicenergistics_ce.item;

import appeng.api.parts.IPartHost;
import appeng.api.networking.IGrid;
import appeng.items.materials.UpgradeCardItem;
import appeng.me.service.P2PService;
import appeng.util.Platform;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergistics_ce.part.PartVisInterface;

public final class ItemVisConnectionCard extends UpgradeCardItem {
    private static final String FREQUENCY = "VisRelayFrequency";
    public ItemVisConnectionCard(Properties properties) {
        super(properties);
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
                        player.sendOverlayMessage(Component.translatable("item.thaumicenergistics_ce.vis_connection_card.output_required"));
                    }
                    return InteractionResult.FAIL;
                }
                if (!context.getLevel().isClientSide()) {
                    bind(stack, context.getLevel().dimension().identifier().toString(),
                            context.getClickedPos(), relay.getSide());
                    if (relay.getFrequency() != 0) {
                        var tag = stack.get(DataComponents.CUSTOM_DATA).copyTag();
                        tag.putShort(FREQUENCY, relay.getFrequency());
                        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
                    }
                    player.sendOverlayMessage(Component.translatable("item.thaumicenergistics_ce.vis_connection_card.bound",
                            context.getClickedPos().getX(), context.getClickedPos().getY(), context.getClickedPos().getZ()));
                }
                return InteractionResult.SUCCESS;
            }
        }
        return super.onItemUseFirst(stack, context);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
            net.minecraft.world.item.component.TooltipDisplay display,
            java.util.function.Consumer<Component> lines, net.minecraft.world.item.TooltipFlag flags) {
        super.appendHoverText(stack, context, display, lines, flags);
        lines.accept(Component.translatable("item.thaumicenergistics_ce.vis_connection_card.bind_hint"));
        var data = stack.get(DataComponents.CUSTOM_DATA);
        if (data != null) {
            var tag = data.copyTag();
            short frequency = tag.getShortOr(FREQUENCY, (short) 0);
            if (frequency != 0) {
                lines.accept(Component.translatable("item.thaumicenergistics_ce.vis_connection_card.frequency",
                        Platform.p2p().toColoredHexString(frequency)));
                return;
            }
            if (!tag.contains("VisRelayPosition")) {
                return;
            }
            var pos = BlockPos.of(tag.getLongOr("VisRelayPosition", 0));
            lines.accept(Component.translatable("item.thaumicenergistics_ce.vis_connection_card.binding",
                    tag.getStringOr("VisRelayDimension", ""), pos.getX(), pos.getY(), pos.getZ(),
                    tag.getStringOr("VisRelaySide", "")));
        }
    }

    public static void bind(ItemStack stack, String dimension, BlockPos pos, Direction side) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        CompoundTag tag = data == null ? new CompoundTag() : data.copyTag();
        tag.putString("VisRelayDimension", dimension);
        tag.putLong("VisRelayPosition", pos.asLong());
        tag.putString("VisRelaySide", side.getSerializedName());
        tag.remove(FREQUENCY);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static @Nullable PartVisInterface resolve(ServerLevel level, @Nullable IGrid grid, ItemStack card) {
        var data = card.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return null;
        }
        var tag = data.copyTag();
        short frequency = tag.getShortOr(FREQUENCY, (short) 0);
        var original = resolvePosition(level, tag);
        if (frequency == 0) {
            return original;
        }
        if (grid == null) {
            return null;
        }
        if (original != null && original.getMainNode().getGrid() == grid && original.getFrequency() == frequency) {
            return original;
        }
        return P2PService.get(grid).getOutputs(frequency, PartVisInterface.class)
                .filter(PartVisInterface::isActive)
                .findFirst().orElse(null);
    }

    private static @Nullable PartVisInterface resolvePosition(ServerLevel level, CompoundTag tag) {
        if (!tag.contains("VisRelayPosition")
                || !level.dimension().identifier().toString().equals(tag.getStringOr("VisRelayDimension", ""))) {
            return null;
        }
        BlockPos pos = BlockPos.of(tag.getLongOr("VisRelayPosition", 0));
        Direction side = Direction.byName(tag.getStringOr("VisRelaySide", ""));
        if (side == null || !level.hasChunkAt(pos)) {
            return null;
        }
        if (level.getBlockEntity(pos) instanceof IPartHost host
                && host.getPart(side) instanceof PartVisInterface relay && relay.isOutput() && relay.isActive()) {
            return relay;
        }
        return null;
    }
}
