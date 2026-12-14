package com.beiwu.thaumicenergistics_ce.mixin;

import appeng.api.util.DimensionalBlockPos;
import appeng.blockentity.AEBaseBlockEntity;
import appeng.hooks.WrenchHook;
import appeng.util.InteractionUtil;
import appeng.util.Platform;
import com.beiwu.thaumicenergistics_ce.block.BlockOccultMonitor;
import com.beiwu.thaumicenergistics_ce.block.ThEBaseEntityBlock;
import com.beiwu.thaumicenergistics_ce.blockentity.occultmonitor.BlockEntityOccultMonitor;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import com.beiwu.thaumicenergistics_ce.item.ThaumicTools;
import org.spongepowered.asm.mixin.Unique;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = WrenchHook.class, remap = false)
abstract class TECEWrenchHookMixin {
    @Inject(method = "onPlayerUseBlock", at = @At("HEAD"), cancellable = true)
    private static void tece$dismantle(Player player, Level level, InteractionHand hand, BlockHitResult hit,
            CallbackInfoReturnable<InteractionResult> callback) {
        if (!InteractionUtil.isInAlternateUseMode(player)
                || !InteractionUtil.canWrenchDisassemble(player.getItemInHand(hand))) {
            return;
        }
        var pos = hit.getBlockPos();
        var state = level.getBlockState(pos);
        var block = state.getBlock();
        var blockEntity = level.getBlockEntity(pos);
        if (!(block instanceof ThEBaseEntityBlock) || blockEntity == null
                || (blockEntity instanceof AEBaseBlockEntity && !(block instanceof BlockOccultMonitor))) {
            return;
        }
        if (!(level instanceof ServerLevel server)) {
            callback.setReturnValue(InteractionResult.SUCCESS);
            return;
        }
        if (!Platform.hasPermissions(new DimensionalBlockPos(level, pos), player)) {
            callback.setReturnValue(InteractionResult.FAIL);
            return;
        }
        var drops = player.isCreative() ? List.<ItemStack>of()
                : Block.getDrops(state, server, pos, blockEntity, player, player.getItemInHand(hand));
        // Withdraw the book before removal so only one path can return it.
        var monitor = blockEntity instanceof BlockEntityOccultMonitor occult ? occult : null;
        ItemStack book = monitor == null ? null : monitor.interact(ItemStack.EMPTY, true);
        if (!server.destroyBlock(pos, false, player)) {
            if (book != null) {
                monitor.interact(book, false);
            }
            callback.setReturnValue(InteractionResult.FAIL);
            return;
        }
        if (book != null) {
            player.getInventory().placeItemBackInInventory(book);
        }
        drops.forEach(player.getInventory()::placeItemBackInInventory);
        callback.setReturnValue(InteractionResult.SUCCESS);
    }

    @WrapMethod(method = "onPlayerUseBlock")
    private static InteractionResult tece$wearAfterAe2WrenchUse(Player player, Level level,
            InteractionHand hand, BlockHitResult hit, Operation<InteractionResult> original) {
        InteractionResult result = original.call(player, level, hand, hit);
        if (level instanceof ServerLevel && result.consumesAction()) {
            tece$wearWrench(player, hand);
        }
        return result;
    }

    @Unique
    private static void tece$wearWrench(Player player, InteractionHand hand) {
        ItemStack wrench = player.getItemInHand(hand);
        if (!player.isCreative() && wrench.getItem() instanceof ThaumicTools.Wrench) {
            wrench.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        }
    }
}
