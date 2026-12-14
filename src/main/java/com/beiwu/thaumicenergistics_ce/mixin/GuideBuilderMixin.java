package com.beiwu.thaumicenergistics_ce.mixin;

import com.beiwu.thaumicenergistics_ce.ThEIds;
import com.beiwu.thaumicenergistics_ce.client.gui.CrossGuideLink;
import guideme.GuideBuilder;
import guideme.compiler.TagCompiler;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GuideBuilder.class, remap = false)
public abstract class GuideBuilderMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void tece$registerCrossLinks(ResourceLocation guideId, CallbackInfo ci) {
        if (guideId.equals(ThEIds.id("guide"))
                || guideId.equals(ResourceLocation.fromNamespaceAndPath(ThEIds.AE2, "guide"))) {
            ((GuideBuilder) (Object) this).extension(TagCompiler.EXTENSION_POINT, new CrossGuideLink());
        }
    }
}
