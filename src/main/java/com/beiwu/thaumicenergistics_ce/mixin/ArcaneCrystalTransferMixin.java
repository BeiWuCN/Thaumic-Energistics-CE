package com.beiwu.thaumicenergistics_ce.mixin;

import appeng.core.network.serverbound.FillCraftingGridFromRecipePacket;
import com.beiwu.thaumicenergistics_ce.compat.thaumaturge.TcRegistry;
import com.beiwu.thaumicenergistics_ce.menu.MenuArcaneCraftingTerminal;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = FillCraftingGridFromRecipePacket.class, remap = false)
abstract class ArcaneCrystalTransferMixin {
    @Shadow @Final private NonNullList<ItemStack> ingredientTemplates;

    @ModifyReturnValue(method = "getDesiredIngredients", at = @At("RETURN"))
    private List<Optional<Ingredient>> tece$preserveCrystalAspect(List<Optional<Ingredient>> ingredients, ServerPlayer player) {
        if (!(player.containerMenu instanceof MenuArcaneCraftingTerminal)
                || ingredients == null || ingredients.size() != ingredientTemplates.size()) {
            return ingredients;
        }
        var exact = new ArrayList<>(ingredients);
        for (int i = 0; i < ingredientTemplates.size(); i++) {
            ItemStack template = ingredientTemplates.get(i);
            if (TcRegistry.crystalAspect(template) != null) {
                exact.set(i, Optional.of(TcRegistry.crystalTransferIngredient(template)));
            }
        }
        return exact;
    }
}
