package com.beiwu.thaumicenergisticsce.recipe.arcane;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.recipe.IArcaneRecipe;
import com.leclowndu93150.thaumaturge.content.recipe.workbench.ArcaneShapedCraftingRecipe;
import com.leclowndu93150.thaumaturge.content.recipe.workbench.ArcaneShapelessCraftingRecipe;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergisticsce.compat.thaumaturge.TcRegistry;

/**
 * 3x3 网格是否代表某个奥术配方：有序配方做放置与镜像匹配，无序配方按完整指派匹配。
 * 同时逐格检查样板接受哪些物品。
 */
final class ArcaneGridMatcher {

    private ArcaneGridMatcher() {}

    static boolean satisfiesGrid(IArcaneRecipe recipe, List<ItemStack> cells, @Nullable Level level) {
        if (recipe instanceof ArcaneShapedCraftingRecipe shaped) {
            List<Ingredient> ingredients = shaped.getIngredients();
            int width = shaped.getWidth();
            int height = shaped.getHeight();
            if (width < 1 || height < 1 || width > ThEArcanePattern.GRID_SIDE
                    || height > ThEArcanePattern.GRID_SIDE) {
                return false;
            }
            if (ingredients.size() < width * height) {
                return false;
            }
            for (int originX = 0; originX + width <= ThEArcanePattern.GRID_SIDE; originX++) {
                for (int originY = 0; originY + height <= ThEArcanePattern.GRID_SIDE; originY++) {
                    for (boolean mirrored : new boolean[] {false, true}) {
                        if (fitsAt(cells, ingredients, width, height, originX, originY, mirrored)) {
                            return true;
                        }
                    }
                }
            }
            return false;
        }
        if (recipe instanceof ArcaneShapelessCraftingRecipe shapeless) {
            return fitsShapeless(cells, shapeless.getIngredients());
        }
        return false;
    }

    // Match the delivered quantities, including repeated cells and physical crystals.
    static boolean acceptsInputs(
            List<ItemStack> grid, List<TagKey<Item>> cellTags, AspectList crystals, List<ItemStack> inputs) {
        List<ItemStack> remaining = new ArrayList<>();
        for (ItemStack input : inputs) {
            if (!input.isEmpty()) remaining.add(input.copy());
        }
        for (AspectInstance crystal : crystals.entries()) {
            ItemStack wanted = TcRegistry.crystalFor(crystal.aspect(), crystal.amount());
            if (wanted.isEmpty()) return false;
            int need = crystal.amount();
            for (ItemStack input : remaining) {
                if (input.isEmpty() || !ItemStack.isSameItemSameComponents(wanted, input)) continue;
                int used = Math.min(need, input.getCount());
                input.shrink(used);
                need -= used;
                if (need == 0) break;
            }
            if (need != 0) return false;
        }

        List<Integer> cells = new ArrayList<>();
        for (int i = 0; i < grid.size(); i++) {
            var stack = grid.get(i);
            if (stack.isEmpty()) continue;
            for (int n = 0; n < stack.getCount(); n++) cells.add(i);
        }
        ItemStack[] assigned = new ItemStack[cells.size()];
        int matched = 0;
        for (ItemStack input : remaining) {
            if (input.getCount() > cells.size() - matched) return false;
            for (int n = 0; n < input.getCount(); n++) {
                if (!assignInput(input, grid, cellTags, cells, assigned, new boolean[cells.size()])) return false;
                matched++;
            }
        }
        return matched > 0 && matched == cells.size();
    }

    // A specific ingredient and a tag may both accept the same stack. Reassign earlier matches as needed.
    private static boolean assignInput(ItemStack input, List<ItemStack> grid, List<TagKey<Item>> tags,
            List<Integer> cells, ItemStack[] assigned, boolean[] visited) {
        for (int i = 0; i < cells.size(); i++) {
            if (visited[i]) continue;
            int cell = cells.get(i);
            var tag = tagAt(tags, cell);
            if (tag == null ? !ItemStack.isSameItemSameComponents(grid.get(cell), input) : !input.is(tag)) continue;
            visited[i] = true;
            if (assigned[i] == null || assignInput(assigned[i], grid, tags, cells, assigned, visited)) {
                assigned[i] = input;
                return true;
            }
        }
        return false;
    }

    private static @Nullable TagKey<Item> tagAt(List<TagKey<Item>> cellTags, int cell) {
        if (cell < 0 || cell >= cellTags.size()) {
            return null;
        }
        return cellTags.get(cell);
    }

    /**
     * 有序配方的一次放置匹配：材料按配方自身的行宽索引。
     * 网格是三格宽，两格宽的样板照三格读会比对到错误的列。
     */
    private static boolean fitsAt(
            List<ItemStack> cells,
            List<Ingredient> ingredients,
            int width,
            int height,
            int originX,
            int originY,
            boolean mirrored) {
        for (int y = 0; y < ThEArcanePattern.GRID_SIDE; y++) {
            for (int x = 0; x < ThEArcanePattern.GRID_SIDE; x++) {
                ItemStack cell = cells.get(y * ThEArcanePattern.GRID_SIDE + x);
                int localX = x - originX;
                int localY = y - originY;
                boolean covered = localX >= 0 && localX < width && localY >= 0 && localY < height;
                if (!covered) {
                    if (!cell.isEmpty()) {
                        return false;
                    }
                    continue;
                }
                int column = mirrored ? width - localX - 1 : localX;
                Ingredient ingredient = ingredients.get(localY * width + column);
                // 图案里的空洞是「这里必须空着」，不是「任何东西都不收」。
                // 拿 Ingredient.EMPTY.test(空格) 去问只会得到 false，带空洞的配方就永远对不上。
                if (ingredient == null || ingredient.isEmpty()) {
                    if (!cell.isEmpty()) {
                        return false;
                    }
                    continue;
                }
                if (!ingredient.test(cell)) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * 无序配方的材料是否刚好用尽、没有剩余：走完整匹配，与工作台的 {@code RecipeMatcher} 相同，不是贪心扫描。
     * 橡木要占用「橡木木板」槽位。
     */
    private static boolean fitsShapeless(List<ItemStack> cells, List<Ingredient> ingredients) {
        List<ItemStack> present = new ArrayList<>(cells.size());
        for (ItemStack cell : cells) {
            if (!cell.isEmpty()) {
                present.add(cell);
            }
        }
        if (present.size() != ingredients.size()) {
            return false;
        }
        return assignable(present, ingredients, new boolean[ingredients.size()], 0);
    }

    private static boolean assignable(
            List<ItemStack> items, List<Ingredient> ingredients, boolean[] used, int index) {
        if (index >= items.size()) {
            return true;
        }
        ItemStack item = items.get(index);
        for (int i = 0; i < ingredients.size(); i++) {
            if (used[i] || !ingredients.get(i).test(item)) {
                continue;
            }
            used[i] = true;
            if (assignable(items, ingredients, used, index + 1)) {
                return true;
            }
            used[i] = false;
        }
        return false;
    }
}
