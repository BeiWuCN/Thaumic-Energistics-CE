package com.beiwu.thaumicenergistics_ce.mixin;

import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.stacks.KeyCounter;
import appeng.crafting.execution.CraftingCpuLogic;
import appeng.crafting.execution.ExecutingCraftingJob;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import com.beiwu.thaumicenergistics_ce.blockentity.assembler.AssemblerCraftRequests;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CraftingCpuLogic.class)
abstract class AssemblerCraftingCpuMixin {
    @Shadow @Final CraftingCPUCluster cluster;
    @Shadow private ExecutingCraftingJob job;

    @WrapOperation(method = "executeCrafting", at = @At(value = "INVOKE",
            target = "Lappeng/api/networking/crafting/ICraftingProvider;pushPattern(Lappeng/api/crafting/IPatternDetails;[Lappeng/api/stacks/KeyCounter;)Z"))
    private boolean tece$dispatch(ICraftingProvider provider, IPatternDetails pattern, KeyCounter[] inputs, Operation<Boolean> original) {
        var id = ((ExecutingCraftingJobAccessor) (Object) job).tece$getLink().getCraftingID();
        return AssemblerCraftRequests.dispatch(id, () -> original.call(provider, pattern, inputs));
    }

    @Inject(method = "finishJob", at = @At("HEAD"))
    private void tece$cancelAssemblers(boolean succeeded, CallbackInfo ci) {
        if (!succeeded && job != null && (Object) cluster.getLevel() instanceof ServerLevel level) {
            var id = ((ExecutingCraftingJobAccessor) (Object) job).tece$getLink().getCraftingID();
            AssemblerCraftRequests.cancel(level, id);
        }
    }
}
