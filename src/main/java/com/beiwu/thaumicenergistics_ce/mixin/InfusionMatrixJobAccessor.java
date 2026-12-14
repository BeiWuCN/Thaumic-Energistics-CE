package com.beiwu.thaumicenergistics_ce.mixin;

import com.leclowndu93150.thaumaturge.content.infusion.InfusionCraftJob;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionInput;
import net.minecraft.server.level.ServerLevel;

@Mixin(targets = "com.leclowndu93150.thaumaturge.content.infusion.BlockEntityInfusionMatrix", remap = false)
public interface InfusionMatrixJobAccessor {
    @Invoker("stagedInput")
    @Nullable InfusionInput tece$stagedInput(ServerLevel level);

    @Invoker("projectedCost")
    com.leclowndu93150.thaumaturge.api.aspect.AspectList tece$projectedCost(
            ServerLevel level, com.leclowndu93150.thaumaturge.api.aspect.AspectList cost);

    @Accessor("job")
    @Nullable InfusionCraftJob tece$getJob();
}
