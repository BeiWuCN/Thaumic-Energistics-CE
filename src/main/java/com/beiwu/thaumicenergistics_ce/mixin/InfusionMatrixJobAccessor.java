package com.beiwu.thaumicenergistics_ce.mixin;

import com.leclowndu93150.thaumaturge.content.infusion.InfusionCraftJob;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "com.leclowndu93150.thaumaturge.content.infusion.BlockEntityInfusionMatrix", remap = false)
public interface InfusionMatrixJobAccessor {
    @Accessor("job")
    @Nullable InfusionCraftJob tece$getJob();
}
