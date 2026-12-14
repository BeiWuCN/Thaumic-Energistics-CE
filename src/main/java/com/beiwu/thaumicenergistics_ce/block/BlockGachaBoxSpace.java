package com.beiwu.thaumicenergistics_ce.block;

import com.beiwu.thaumicenergistics_ce.blockentity.gachabox.BlockEntityGachaBox;
import com.beiwu.thaumicenergistics_ce.registry.TECEBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Upper occupied space: no visible geometry or item, but its own terrain-particle material. */
public final class BlockGachaBoxSpace extends Block {
    public static final MapCodec<BlockGachaBoxSpace> CODEC = simpleCodec(BlockGachaBoxSpace::new);

    public BlockGachaBoxSpace(Properties properties) { super(properties); }

    @Override
    protected MapCodec<? extends BlockGachaBoxSpace> codec() { return CODEC; }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, net.minecraft.world.level.BlockGetter level,
            BlockPos pos) {
        BlockState base = level.getBlockState(pos.below());
        return base.is(TECEBlocks.GACHA_BOX.get())
                ? base.getDestroyProgress(player, level, pos.below())
                : super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return new ItemStack(TECEBlocks.GACHA_BOX.get());
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        BlockState base = level.getBlockState(pos.below());
        return base.getBlock() instanceof BlockGachaBox box
                ? box.useItemOn(stack, base, level, pos.below(), player, hand, hit)
                : InteractionResult.PASS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hit) {
        BlockState base = level.getBlockState(pos.below());
        return base.getBlock() instanceof BlockGachaBox box
                ? box.useWithoutItem(base, level, pos.below(), player, hit) : InteractionResult.PASS;
    }

    /**
     * 挖上半格等于挖掉整个箱子，本体从这条路径发一次，不走 {@code destroyBlock} 的战利品：
     * 那条路先掉一份，再经下方箱子移除时回调本格，掉落会是两份。
     * 拿走实体后 {@code getBlockEntity} 为空，重复调用不会再发第二次。
     */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide()) {
            breakBoxBelow(level, pos.below(), !player.isCreative());
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        if (!level.getBlockState(pos).is(this)) {
            breakBoxBelow(level, pos.below(), false);
        }
    }

    private static void breakBoxBelow(Level level, BlockPos boxPos, boolean dropItem) {
        BlockState base = level.getBlockState(boxPos);
        if (!base.is(TECEBlocks.GACHA_BOX.get())
                || !(level.getBlockEntity(boxPos) instanceof BlockEntityGachaBox box)) {
            return;
        }
        box.dropContents(base.getValue(BlockGachaBox.JAR));
        if (dropItem) {
            Block.popResource(level, boxPos, new ItemStack(TECEBlocks.GACHA_BOX.get()));
        }
        level.removeBlock(boxPos, false);
    }
}
