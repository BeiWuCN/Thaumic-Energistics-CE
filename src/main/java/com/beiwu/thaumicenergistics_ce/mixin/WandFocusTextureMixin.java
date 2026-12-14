package com.beiwu.thaumicenergistics_ce.mixin;

import com.beiwu.thaumicenergistics_ce.ThEIds;
import com.beiwu.thaumicenergistics_ce.registry.TECEItems;
import com.leclowndu93150.thaumaturge.client.model.WandItemSpecialRenderer;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = WandItemSpecialRenderer.class, remap = false)
abstract class WandFocusTextureMixin {
    // The renderer supplies its own alpha. Carry the texture choice in the unused high byte.
    @Unique private static final int TECE_WRENCH_TINT = 0x42FFFFFF;
    @Unique private static final ResourceLocation TECE_WRENCH_TEXTURE =
            ThEIds.id("textures/models/ae_wrench_focus.png");

    @ModifyExpressionValue(method = "extract", at = @At(value = "INVOKE",
            target = "Lcom/leclowndu93150/thaumaturge/client/casters/FocusColors;of(Lnet/minecraft/world/item/ItemStack;)I"))
    private static int tece$wrenchTint(int color, ItemStack wand) {
        return com.beiwu.thaumicenergistics_ce.compat.thaumaturge.TcWand.holdsFocus(wand, TECEItems.FOCUS_AEWRENCH.get())
                ? TECE_WRENCH_TINT : color;
    }

    @ModifyExpressionValue(method = "submitFocus", at = @At(value = "FIELD",
            target = "Lcom/leclowndu93150/thaumaturge/client/model/WandItemSpecialRenderer;WAND_TEXTURE:Lnet/minecraft/resources/ResourceLocation;"))
    private static ResourceLocation tece$wrenchTexture(ResourceLocation original, WandItemSpecialRenderer.WandArg arg) {
        return arg.focusColor() == TECE_WRENCH_TINT ? TECE_WRENCH_TEXTURE : original;
    }
}
