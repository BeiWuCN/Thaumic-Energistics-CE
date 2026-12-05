package com.beiwu.thaumicenergistics_ce.integration.jei;

import appeng.api.stacks.AEKey;
import appeng.core.network.serverbound.FillCraftingGridFromRecipePacket;
import appeng.menu.SlotSemantics;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergistics_ce.menu.MenuArcaneCraftingTerminal;
import com.beiwu.thaumicenergistics_ce.part.PartArcaneCraftingTerminal;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public class CraftingRecipeTransfer
        implements IRecipeTransferInfo<MenuArcaneCraftingTerminal, RecipeHolder<CraftingRecipe>>,
                IRecipeTransferHandler<MenuArcaneCraftingTerminal, RecipeHolder<CraftingRecipe>> {

    private static final int GRID_WIDTH = 3;
    private static final int GRID_HEIGHT = 3;

    private static boolean fitsGrid(CraftingRecipe recipe) {
        if (recipe instanceof ShapedRecipe shaped) {
            return shaped.getWidth() <= GRID_WIDTH && shaped.getHeight() <= GRID_HEIGHT;
        }
        PlacementInfo placement = recipe.placementInfo();
        return !placement.isImpossibleToPlace()
                && placement.slotsToIngredientIndex().size() <= GRID_WIDTH * GRID_HEIGHT;
    }

    private final IRecipeTransferHandlerHelper helper;

    public CraftingRecipeTransfer(
            IRecipeTransferHandlerHelper helper) {
        this.helper = helper;
    }


    @Override
    public Class<? extends MenuArcaneCraftingTerminal> getContainerClass() {
        return MenuArcaneCraftingTerminal.class;
    }

    @Override
    public Optional<MenuType<MenuArcaneCraftingTerminal>> getMenuType() {
        // JEI keys handlers by menu class, which is shared by both terminal types.
        return Optional.empty();
    }

    @Override
    public IRecipeType<RecipeHolder<CraftingRecipe>> getRecipeType() {
        return RecipeTypes.CRAFTING;
    }

    @Override
    public boolean canHandle(MenuArcaneCraftingTerminal menu, RecipeHolder<CraftingRecipe> recipe) {
        return fitsGrid(recipe.value());
    }

    @Override
    public List<Slot> getRecipeSlots(MenuArcaneCraftingTerminal menu, RecipeHolder<CraftingRecipe> recipe) {
        List<Slot> grid = menu.getSlots(SlotSemantics.CRAFTING_GRID);
        return grid.size() == PartArcaneCraftingTerminal.GRID_SIZE ? grid : List.of();
    }

    @Override
    public List<Slot> getInventorySlots(MenuArcaneCraftingTerminal menu, RecipeHolder<CraftingRecipe> recipe) {
        return menu.getSlots(SlotSemantics.PLAYER_INVENTORY);
    }


    @Override
    @SuppressWarnings("removal")
    public @Nullable IRecipeTransferError transferRecipe(
            MenuArcaneCraftingTerminal menu,
            RecipeHolder<CraftingRecipe> holder,
            IRecipeSlotsView display,
            Player player,
            boolean maxTransfer,
            boolean doTransfer) {
        CraftingRecipe recipe = holder.value();
        if (!fitsGrid(recipe) || recipe.placementInfo().ingredients().isEmpty()) {
            return helper.createInternalError();
        }
        if (getRecipeSlots(menu, holder).size() != PartArcaneCraftingTerminal.GRID_SIZE) {
            return helper.createInternalError();
        }
        boolean craftable = hasCraftableShortfall(menu, recipe);
        boolean craftMissing = craftable && ArcaneCraftingRecipeTransfer.controlDown();
        if (!doTransfer || (craftable && !craftMissing)) {
            return craftable ? new ArcaneCraftingRecipeTransfer.CraftableIngredients() : null;
        }

        NonNullList<ItemStack> templates =
                NonNullList.withSize(PartArcaneCraftingTerminal.GRID_SIZE, ItemStack.EMPTY);
        ClientPacketDistributor.sendToServer(
                new FillCraftingGridFromRecipePacket(holder.id(), templates, craftMissing));
        return null;
    }

    private static boolean hasCraftableShortfall(MenuArcaneCraftingTerminal menu, CraftingRecipe recipe) {
        var repo = menu.getClientRepo();
        if (repo == null) {
            return false;
        }
        var local = new ArrayList<ItemStack>();
        for (var semantic : List.of(SlotSemantics.CRAFTING_GRID, SlotSemantics.PLAYER_INVENTORY,
                SlotSemantics.PLAYER_HOTBAR)) {
            for (var slot : menu.getSlots(semantic)) {
                if (slot.hasItem()) {
                    local.add(slot.getItem().copy());
                }
            }
        }
        Map<AEKey, Long> reserved = new HashMap<>();
        for (var ingredient : recipe.placementInfo().ingredients()) {
            var carried = local.stream().filter(stack -> !stack.isEmpty() && ingredient.test(stack)).findFirst();
            if (carried.isPresent()) {
                carried.get().shrink(1);
                continue;
            }
            var entries = repo.getByIngredient(ingredient);
            var stocked = entries.stream().filter(entry ->
                    entry.getStoredAmount() > reserved.getOrDefault(entry.getWhat(), 0L)).findFirst();
            if (stocked.isPresent()) {
                reserved.merge(stocked.get().getWhat(), 1L, Long::sum);
            } else if (entries.stream().anyMatch(entry -> entry.isCraftable())) {
                return true;
            }
        }
        return false;
    }
}
