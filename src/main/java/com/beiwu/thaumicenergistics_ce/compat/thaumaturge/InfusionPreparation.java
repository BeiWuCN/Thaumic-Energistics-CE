package com.beiwu.thaumicenergistics_ce.compat.thaumaturge;

import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionInput;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionRecipe;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

public record InfusionPreparation(ItemStack result, AspectList cost, int instability, boolean exact, IngredientIcon center,
        List<Component> lines, List<IngredientIcon> icons) {
    public static final InfusionPreparation EMPTY =
            new InfusionPreparation(ItemStack.EMPTY, AspectList.EMPTY, 0, false, IngredientIcon.EMPTY, List.of(), List.of());
    private static final String KEY = "thaumicenergistics_ce.monitor.bubble.";

    public record IngredientIcon(ItemStack stack, boolean ready) {
        public static final IngredientIcon EMPTY = new IngredientIcon(ItemStack.EMPTY, false);
        public static final com.mojang.serialization.Codec<IngredientIcon> CODEC =
                com.mojang.serialization.codecs.RecordCodecBuilder.create(instance -> instance.group(
                        ItemStack.OPTIONAL_CODEC.fieldOf("stack").forGetter(IngredientIcon::stack),
                        com.mojang.serialization.Codec.BOOL.fieldOf("ready").forGetter(IngredientIcon::ready)
                ).apply(instance, IngredientIcon::new));

        @Override
        public boolean equals(Object other) {
            return other instanceof IngredientIcon icon && ready == icon.ready && ItemStack.matches(stack, icon.stack);
        }

        @Override
        public int hashCode() {
            return 31 * stack.getItem().hashCode() + Boolean.hashCode(ready);
        }
    }

    static Component line(String name, boolean ready, Object... values) {
        return Component.translatable(KEY + name, values).withStyle(ready ? ChatFormatting.GREEN : ChatFormatting.RED);
    }

    record Candidate(InfusionRecipe recipe, InfusionInput input, boolean exact, boolean catalyst, int[] assignments) {
        static Candidate of(InfusionRecipe recipe, InfusionInput input, boolean exact, boolean catalyst) {
            var components = recipe.components();
            var actual = input.components();
            int[] assigned = new int[actual.size()];
            Arrays.fill(assigned, -1);
            for (int expected = 0; expected < components.size(); expected++) {
                assign(expected, components, actual, assigned, new boolean[actual.size()]);
            }
            return new Candidate(recipe, input, exact, catalyst, assigned);
        }

        private static boolean assign(int expected, List<Ingredient> components, List<ItemStack> actual,
                int[] assigned, boolean[] seen) {
            for (int slot = 0; slot < actual.size(); slot++) {
                if (!seen[slot] && components.get(expected).test(actual.get(slot))) {
                    seen[slot] = true;
                    if (assigned[slot] < 0 || assign(assigned[slot], components, actual, assigned, seen)) {
                        assigned[slot] = expected;
                        return true;
                    }
                }
            }
            return false;
        }

        int differences() {
            int matched = (int) Arrays.stream(assignments).filter(index -> index >= 0).count();
            return recipe.components().size() + assignments.length - 2 * matched;
        }

        InfusionPreparation preview(ItemStack result, AspectList cost) {
            List<Component> lines = new ArrayList<>();
            ItemStack center = catalyst ? input.catalyst() : representative(recipe.catalyst());
            ItemStack[] matched = new ItemStack[recipe.components().size()];
            for (int slot = 0; slot < assignments.length; slot++) {
                int expected = assignments[slot];
                if (expected >= 0) matched[expected] = input.components().get(slot);
            }
            List<IngredientIcon> icons = new ArrayList<>();
            for (int expected = 0; expected < matched.length; expected++) {
                Ingredient ingredient = recipe.components().get(expected);
                ItemStack present = matched[expected];
                ItemStack icon = present == null ? representative(ingredient) : present;
                icons.add(new IngredientIcon(icon.copyWithCount(1), present != null));
            }
            long extras = Arrays.stream(assignments).filter(index -> index < 0).count();
            if (extras > 0) lines.add(line("extra_count", false, extras));
            return new InfusionPreparation(result, cost, recipe.instability(), exact,
                    new IngredientIcon(center.copyWithCount(1), catalyst), List.copyOf(lines), List.copyOf(icons));
        }
    }

    private static ItemStack representative(Ingredient ingredient) {
        return ingredient.items().findFirst().map(holder -> new ItemStack(holder.value())).orElse(ItemStack.EMPTY);
    }
}
