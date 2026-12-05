package com.beiwu.thaumicenergistics_ce.mixin;

import com.beiwu.thaumicenergistics_ce.compat.thaumaturge.TcRegistry;
import com.beiwu.thaumicenergistics_ce.integration.ae2.ClientRegistries;
import com.leclowndu93150.thaumaturge.compat.jei.category.ArcaneWorkbenchCategory;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mezz.jei.api.gui.builder.IIngredientAcceptor;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ArcaneWorkbenchCategory.class, remap = false)
abstract class ArcaneJeiCrystalDisplayMixin {
    @WrapOperation(method = {"layoutShaped", "layoutShapeless"}, at = @At(value = "INVOKE",
            target = "Lmezz/jei/api/gui/builder/IRecipeSlotBuilder;addIngredients(Lnet/minecraft/world/item/crafting/Ingredient;)Lmezz/jei/api/gui/builder/IIngredientAcceptor;"))
    private IIngredientAcceptor<?> tece$showCrystalVariants(IRecipeSlotBuilder slot, Ingredient ingredient,
            Operation<IIngredientAcceptor<?>> original) {
        var crystals = TcRegistry.crystalIngredientVariants(ingredient, ClientRegistries.get());
        return crystals.isEmpty() ? original.call(slot, ingredient) : slot.addItemStacks(crystals);
    }
}
