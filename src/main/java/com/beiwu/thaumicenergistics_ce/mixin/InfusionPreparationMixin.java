package com.beiwu.thaumicenergistics_ce.mixin;

import com.beiwu.thaumicenergistics_ce.blockentity.occultmonitor.OccultMonitorCraftPulse;
import com.leclowndu93150.thaumaturge.content.infusion.BlockEntityInfusionMatrix;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.leclowndu93150.thaumaturge.content.infusion.BlockEntityInfusionMatrix", remap = false)
public abstract class InfusionPreparationMixin {
    @Inject(method = "onCasterRightClick", at = @At("HEAD"))
    private void tece$beginWatching(net.minecraft.world.level.Level level, net.minecraft.world.item.ItemStack caster,
            Player player, net.minecraft.core.BlockPos pos, net.minecraft.core.Direction side,
            net.minecraft.world.InteractionHand hand, CallbackInfoReturnable<Boolean> result) {
        if (level instanceof ServerLevel server) {
            var matrix = (BlockEntityInfusionMatrix) (Object) this;
            OccultMonitorCraftPulse.onWandClick(server, matrix.getBlockPos());
        }
    }

    @Inject(method = "tryStartCraft", at = @At("HEAD"), cancellable = true)
    private void tece$checkEssentia(ServerLevel level, Player player, CallbackInfoReturnable<Boolean> result) {
        var matrix = (BlockEntityInfusionMatrix) (Object) this;
        if (!matrix.isCrafting()) com.beiwu.thaumicenergistics_ce.compat.thaumaturge.TcGolem.clearStarter(matrix);
        if (!matrix.isCrafting() && OccultMonitorCraftPulse.inspectAttempt(level, matrix.getBlockPos(), false)) {
            result.setReturnValue(false);
        }
    }

    @Inject(method = "tryStartCraft", at = @At("RETURN"))
    private void tece$reportFailedAttempt(ServerLevel level, Player player, CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValueZ()) {
            var matrix = (BlockEntityInfusionMatrix) (Object) this;
            OccultMonitorCraftPulse.inspectAttempt(level, matrix.getBlockPos(), true);
        }
    }
}
