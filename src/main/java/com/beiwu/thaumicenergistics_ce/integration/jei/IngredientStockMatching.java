package com.beiwu.thaumicenergistics_ce.integration.jei;

import java.util.Arrays;
import java.util.List;
import java.util.function.BiPredicate;
import net.minecraft.world.item.ItemStack;

/** Assigns distinct units of existing stock to recipe slots, reassigning earlier matches when needed. */
final class IngredientStockMatching {
    private final List<ItemStack> stock;
    private final BiPredicate<Integer, ItemStack> accepts;
    private final int[] slots;

    IngredientStockMatching(List<ItemStack> stock, BiPredicate<Integer, ItemStack> accepts) {
        this.stock = stock;
        this.accepts = accepts;
        this.slots = new int[stock.size()];
        Arrays.fill(slots, -1);
    }

    boolean assign(int slot) {
        return assign(slot, new boolean[stock.size()]);
    }

    ItemStack assignedStack(int slot) {
        for (int item = 0; item < slots.length; item++) {
            if (slots[item] == slot) {
                return stock.get(item);
            }
        }
        return ItemStack.EMPTY;
    }

    private boolean assign(int slot, boolean[] tried) {
        for (int item = 0; item < stock.size(); item++) {
            if (tried[item] || !accepts.test(slot, stock.get(item))) {
                continue;
            }
            tried[item] = true;
            int previous = slots[item];
            if (previous == -1 || assign(previous, tried)) {
                slots[item] = slot;
                return true;
            }
        }
        return false;
    }
}
