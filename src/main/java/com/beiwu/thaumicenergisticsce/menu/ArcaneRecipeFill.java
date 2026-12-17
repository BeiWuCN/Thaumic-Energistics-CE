package com.beiwu.thaumicenergisticsce.menu;

import appeng.api.config.Actionable;
import appeng.api.stacks.AEItemKey;
import appeng.helpers.ICraftingGridMenu.AutoCraftEntry;
import appeng.menu.locator.MenuHostLocator;
import com.beiwu.thaumicenergisticsce.menu.slot.CrystalSlot;
import com.beiwu.thaumicenergisticsce.recipe.arcane.EssentiaCrystals;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

final class ArcaneRecipeFill {
    private record PendingCrystalFill(MenuHostLocator locator, String recipeId, long until,
            List<AutoCraftEntry> ingredients) {}

    private static final WeakHashMap<ServerPlayer, PendingCrystalFill> PENDING_CRYSTAL_FILLS = new WeakHashMap<>();
    private static final int PENDING_CRYSTAL_FILL_TICKS = 20 * 300;

    private final MenuArcaneCraftingTerminal menu;

    ArcaneRecipeFill(MenuArcaneCraftingTerminal menu) {
        this.menu = menu;
    }

    void track(ServerPlayer player, List<AutoCraftEntry> entries) {
        var pending = PENDING_CRYSTAL_FILLS.get(player);
        if (pending != null && Objects.equals(menu.getLocator(), pending.locator())) {
            PENDING_CRYSTAL_FILLS.put(player, new PendingCrystalFill(
                    pending.locator(), pending.recipeId(), pending.until(), List.copyOf(entries)));
        }
    }

    void fillRecipeMax(String recipeId) {
        if (!menu.isValidMenu() || !menu.stillValid(menu.getPlayer()) || !menu.canCraft() || menu.resultSlot() == null
                || !menu.resultSlot().matchesTransferredRecipe(recipeId)) {
            return;
        }

        var byItem = new LinkedHashMap<AEItemKey, List<Integer>>();
        int batches = Integer.MAX_VALUE;
        for (int slot = 0; slot < menu.getCraftingMatrix().size(); slot++) {
            ItemStack stack = menu.getCraftingMatrix().getStackInSlot(slot);
            var key = AEItemKey.of(stack);
            if (key != null) {
                byItem.computeIfAbsent(key, ignored -> new ArrayList<>()).add(slot);
                batches = Math.min(batches, stack.getMaxStackSize());
            }
        }
        if (byItem.isEmpty()) {
            return;
        }

        Inventory playerInventory = menu.getPlayerInventory();
        for (var entry : byItem.entrySet()) {
            var key = entry.getKey();
            var slots = entry.getValue();
            int needed = extraIngredientsFor(slots, batches);
            long available = menu.extractIngredient(key, needed, Actionable.SIMULATE);
            for (int slot = 0; slot < Inventory.INVENTORY_SIZE && available < needed; slot++) {
                if (menu.isPlayerInventorySlotLocked(slot)) continue;
                ItemStack stack = playerInventory.getItem(slot);
                if (key.equals(AEItemKey.of(stack))) {
                    available += stack.getCount();
                }
            }
            while (batches > 1 && extraIngredientsFor(slots, batches) > available) {
                batches--;
            }
        }

        for (int batch = 2; batch <= batches; batch++) {
            for (var entry : byItem.entrySet()) {
                var key = entry.getKey();
                for (int slot : entry.getValue()) {
                    ItemStack stack = menu.getCraftingMatrix().getStackInSlot(slot);
                    if (stack.getCount() >= batch) {
                        continue;
                    }
                    if (!takeExtraIngredient(playerInventory, key)) {
                        fillRecipeCrystals(recipeId, batch - 1);
                        menu.broadcastChanges();
                        return;
                    }
                    menu.getCraftingMatrix().setItemDirect(slot, stack.copyWithCount(stack.getCount() + 1));
                }
            }
        }
        fillRecipeCrystals(recipeId, batches);
        menu.broadcastChanges();
    }

    private int extraIngredientsFor(List<Integer> slots, int batches) {
        int needed = 0;
        for (int slot : slots) {
            needed += Math.max(0, batches - menu.getCraftingMatrix().getStackInSlot(slot).getCount());
        }
        return needed;
    }

    private boolean takeExtraIngredient(Inventory inventory, AEItemKey key) {
        if (menu.extractIngredient(key, 1, Actionable.MODULATE) > 0) {
            return true;
        }
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            if (!menu.isPlayerInventorySlotLocked(slot) && key.equals(AEItemKey.of(inventory.getItem(slot)))) {
                return !inventory.removeItem(slot, 1).isEmpty();
            }
        }
        return false;
    }

    void cancelQueuedCrystalFill() {
        if (!(menu.getPlayer() instanceof ServerPlayer player) || player.containerMenu != menu) {
            return;
        }
        var pending = PENDING_CRYSTAL_FILLS.get(player);
        if (pending != null && Objects.equals(menu.getLocator(), pending.locator())) {
            PENDING_CRYSTAL_FILLS.remove(player);
        }
    }

    void queueRecipeCrystals(String recipeId) {
        if (menu.getPlayer() instanceof ServerPlayer player && menu.isValidMenu()
                && menu.stillValid(player) && menu.canCraft() && menu.getLocator() != null && !recipeId.isBlank()) {
            PENDING_CRYSTAL_FILLS.put(player, new PendingCrystalFill(
                    menu.getLocator(), recipeId, player.level().getGameTime() + PENDING_CRYSTAL_FILL_TICKS, List.of()));
        }
    }

    void completeQueuedCrystalFill() {
        if (!(menu.getPlayer() instanceof ServerPlayer player) || player.containerMenu != menu
                || menu.resultSlot() == null || player.tickCount % 10 != 0) {
            return;
        }
        var pending = PENDING_CRYSTAL_FILLS.get(player);
        if (pending == null) {
            return;
        }
        if (player.level().getGameTime() > pending.until()) {
            PENDING_CRYSTAL_FILLS.remove(player);
            return;
        }
        if (Objects.equals(menu.getLocator(), pending.locator()) && menu.isValidMenu() && menu.stillValid(player)
                && menu.canCraft() && recoverCraftedIngredients(pending)
                && menu.resultSlot().matchesTransferredRecipe(pending.recipeId())) {
            PENDING_CRYSTAL_FILLS.remove(player);
            fillRecipeCrystals(pending.recipeId(), 1);
        }
    }

    private boolean recoverCraftedIngredients(PendingCrystalFill pending) {
        if (menu.resultSlot().matchesTransferredRecipe(pending.recipeId())) {
            return true;
        }
        var node = menu.getGridNode();
        if (node == null || pending.ingredients().isEmpty()) {
            return false;
        }
        var proposed = new ArrayList<ItemStack>(menu.getCraftingMatrix().size());
        for (int slot = 0; slot < menu.getCraftingMatrix().size(); slot++) {
            proposed.add(menu.getCraftingMatrix().getStackInSlot(slot));
        }
        var missing = new LinkedHashMap<Integer, AEItemKey>();
        var counts = new LinkedHashMap<AEItemKey, Integer>();
        for (var entry : pending.ingredients()) {
            if (node.getGrid().getCraftingService().isRequesting(entry.what())) {
                return false;
            }
            for (int slot : entry.slots()) {
                if (slot < 0 || slot >= proposed.size()) {
                    return false;
                }
                ItemStack existing = proposed.get(slot);
                if (existing.isEmpty()) {
                    proposed.set(slot, entry.what().toStack());
                    missing.put(slot, entry.what());
                    counts.merge(entry.what(), 1, Integer::sum);
                } else if (!entry.what().equals(AEItemKey.of(existing))) {
                    return false;
                }
            }
        }
        if (!menu.resultSlot().matchesTransferredRecipe(pending.recipeId(), proposed)) {
            return false;
        }
        for (var entry : counts.entrySet()) {
            if (menu.extractIngredient(entry.getKey(), entry.getValue(), Actionable.SIMULATE) < entry.getValue()) {
                return false;
            }
        }
        for (var entry : missing.entrySet()) {
            if (!takeExtraIngredient(menu.getPlayerInventory(), entry.getValue())) {
                return false;
            }
            menu.getCraftingMatrix().setItemDirect(entry.getKey(), entry.getValue().toStack());
        }
        return true;
    }

    void fillRecipeCrystals(String recipeId, int batches) {
        if (!menu.isValidMenu() || !menu.stillValid(menu.getPlayer()) || !menu.canCraft() || menu.resultSlot() == null) {
            return;
        }

        boolean changed = false;
        var slots = menu.crystalSlots();
        for (var entry : menu.resultSlot().crystalsForTransfer(recipeId).entries()) {
            var aspect = entry.aspect().unwrapKey().orElse(null);
            if (aspect == null) {
                continue;
            }
            ItemStack crystal = EssentiaCrystals.create(entry.aspect(), 1);
            var key = AEItemKey.of(crystal);
            if (key == null) {
                continue;
            }
            for (Slot slot : slots) {
                if (!(slot instanceof CrystalSlot target) || !aspect.equals(target.requiredAspect())
                        || !target.mayPlace(crystal)) {
                    continue;
                }
                ItemStack existing = target.getItem();
                if (!existing.isEmpty() && !ItemStack.isSameItemSameComponents(existing, crystal)) {
                    break;
                }
                int wanted = (int) Math.min((long) entry.amount() * batches, target.getMaxStackSize(crystal)) - existing.getCount();
                if (wanted > 0) {
                    long moved = menu.extractIngredient(key, wanted, Actionable.MODULATE);
                    var inventory = menu.getPlayerInventory();
                    for (int i = 0; i < Inventory.INVENTORY_SIZE && moved < wanted; i++) {
                        if (!menu.isPlayerInventorySlotLocked(i) && key.equals(AEItemKey.of(inventory.getItem(i)))) {
                            moved += inventory.removeItem(i, wanted - (int) moved).getCount();
                        }
                    }
                    if (moved > 0) {
                        menu.crystalInventory().setItemDirect(target.getContainerSlot(),
                                crystal.copyWithCount(existing.getCount() + (int) moved));
                        changed = true;
                    }
                }
                break;
            }
        }
        if (changed) {
            menu.broadcastChanges();
        }
    }
}
