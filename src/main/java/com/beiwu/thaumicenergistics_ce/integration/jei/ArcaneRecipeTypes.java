package com.beiwu.thaumicenergistics_ce.integration.jei;

import com.leclowndu93150.thaumaturge.api.recipe.IArcaneRecipe;
import com.leclowndu93150.thaumaturge.content.recipe.workbench.ArcaneShapedCraftingRecipe;
import com.leclowndu93150.thaumaturge.content.recipe.workbench.ArcaneShapelessCraftingRecipe;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergistics_ce.recipe.arcane.ThEArcanePattern;
import com.beiwu.thaumicenergistics_ce.integration.ae2.ClientRegistries;
import com.beiwu.thaumicenergistics_ce.util.ThELog;

/**
 * 怎么读 Thaumaturge 奥术配方的网格：一次转移会填的九个格子，以及放不放得下。
 * 它不点 JEI 类型，专用服务端没有 JEI 可借；那是 [ArcaneJeiRecipeType] 的事。
 */
public final class ArcaneRecipeTypes {

    private ArcaneRecipeTypes() {}

    /**
     * 配方要的九个网格格，按阅读顺序，给成变体列表；空列表就是空格。
     * 从样板读：每格一个物品堆，不是完整原料。
     */
    public static @Nullable List<List<ItemStack>> cellsFor(RecipeHolder<?> holder) {
        if (!(holder.value() instanceof IArcaneRecipe arcane)) {
            return null;
        }
        if (arcane instanceof ArcaneShapedCraftingRecipe shaped) {
            int width = shaped.getWidth();
            int height = shaped.getHeight();
            List<Ingredient> ingredients = shaped.getIngredients();
            if (width < 1 || height < 1 || width > ThEArcanePattern.GRID_SIDE
                    || height > ThEArcanePattern.GRID_SIDE || ingredients.size() < width * height) {
                return null;
            }
            List<List<ItemStack>> cells = new ArrayList<>(ThEArcanePattern.MAX_GRID);
            for (int row = 0; row < ThEArcanePattern.GRID_SIDE; row++) {
                for (int column = 0; column < ThEArcanePattern.GRID_SIDE; column++) {
                    if (row >= height || column >= width) {
                        cells.add(List.of());
                        continue;
                    }
                    var ingredient = ingredients.get(row * width + column);
                    cells.add(ingredient.isEmpty() ? List.of() : java.util.Arrays.stream(ingredient.getItems())
                            .filter(item -> !item.isEmpty()).map(item -> item.copyWithCount(1)).toList());
                }
            }
            return cells;
        }
        if (arcane instanceof ArcaneShapelessCraftingRecipe shapeless) {
            List<List<ItemStack>> cells = new ArrayList<>(ThEArcanePattern.MAX_GRID);
            for (Ingredient ingredient : shapeless.getIngredients()) {
                List<ItemStack> variants = new ArrayList<>();
                if (ingredient != null && !ingredient.isEmpty()) {
                    for (ItemStack item : ingredient.getItems()) {
                        if (!item.isEmpty()) {
                            variants.add(item.copyWithCount(1));
                        }
                    }
                }
                cells.add(variants);
            }
            while (cells.size() < ThEArcanePattern.MAX_GRID) {
                cells.add(List.of());
            }
            return cells;
        }
        return null;
    }

    /**
     * 这配方放不放得进机器的网格：有序配方按自己的形状补齐，总能进 3x3；
     * 无序配方要它的原料进得了九格。
     */
    public static boolean fitsGrid(RecipeHolder<?> holder) {
        List<List<ItemStack>> cells = cellsFor(holder);
        if (cells == null) {
            return false;
        }
        int used = 0;
        for (List<ItemStack> cell : cells) {
            if (!cell.isEmpty()) {
                used++;
            }
        }
        return used > 0;
    }

}
