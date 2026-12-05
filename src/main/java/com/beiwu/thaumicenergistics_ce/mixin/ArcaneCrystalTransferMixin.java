package com.beiwu.thaumicenergistics_ce.mixin;

import appeng.core.network.serverbound.FillCraftingGridFromRecipePacket;
import com.beiwu.thaumicenergistics_ce.compat.thaumaturge.TcRegistry;
import com.beiwu.thaumicenergistics_ce.menu.MenuArcaneCraftingTerminal;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Player;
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
    private NonNullList<Ingredient> tece$preserveCrystalAspect(NonNullList<Ingredient> ingredients, Player player) {
        if (!(player.containerMenu instanceof MenuArcaneCraftingTerminal)
                || ingredients == null || ingredients.size() != ingredientTemplates.size()) {
            return ingredients;
        }
        var exact = NonNullList.withSize(ingredients.size(), Ingredient.EMPTY);
        for (int i = 0; i < ingredients.size(); i++) {
            exact.set(i, ingredients.get(i));
        }
        for (int i = 0; i < ingredientTemplates.size(); i++) {
            ItemStack template = ingredientTemplates.get(i);
            if (TcRegistry.crystalAspect(template) != null) {
                exact.set(i, TcRegistry.crystalTransferIngredient(template));
            }
        }
        return exact;
    }
}
