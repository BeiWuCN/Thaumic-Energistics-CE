package com.beiwu.thaumicenergistics_ce.integration.jei;

import appeng.api.stacks.AEKey;
import appeng.core.network.serverbound.FillCraftingGridFromRecipePacket;
import appeng.menu.SlotSemantics;
import appeng.menu.me.items.CraftingTermMenu;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergistics_ce.menu.MenuArcaneCraftingTerminal;
import com.beiwu.thaumicenergistics_ce.part.PartArcaneCraftingTerminal;

/**
 * 让 JEI 用普通合成配方填奥术合成终端的网格。
 * 这是与奥术处理器并列的第二个处理器，少一个 JEI 按钮就会被当成故障。
 * 与奥术处理器不同，它传配方 id，由 AE2 在原版配方管理器里解析。
 * 转移显式写出，不交给 JEI：JEI 只认识玩家的物品栏，
 * 网络里的库存只有 AE2 自己看得见。
 */
public class CraftingRecipeTransfer
        implements IRecipeTransferInfo<MenuArcaneCraftingTerminal, RecipeHolder<CraftingRecipe>>,
                IRecipeTransferHandler<MenuArcaneCraftingTerminal, RecipeHolder<CraftingRecipe>> {

    private static final int GRID_WIDTH = 3;
    private static final int GRID_HEIGHT = 3;

    private final IRecipeTransferHandlerHelper helper;

    public CraftingRecipeTransfer(IRecipeTransferHandlerHelper helper) {
        this.helper = helper;
    }

    // IRecipeTransferInfo

    @Override
    public Class<? extends MenuArcaneCraftingTerminal> getContainerClass() {
        return MenuArcaneCraftingTerminal.class;
    }

    /**
     * 这个菜单类的任意菜单类型：有线和无线终端共用它，只写一个会让另一个没有转移按钮。
     */
    @Override
    public Optional<MenuType<MenuArcaneCraftingTerminal>> getMenuType() {
        return Optional.empty();
    }

    @Override
    public RecipeType<RecipeHolder<CraftingRecipe>> getRecipeType() {
        return RecipeTypes.CRAFTING;
    }

    /**
     * 这个配方摆不摆得进网格。问的是配方本身，不是扁平原料列表：
     * 拿列表做 3x3 检查会接受一个 4 格宽的配方。
     */
    @Override
    public boolean canHandle(MenuArcaneCraftingTerminal menu, RecipeHolder<CraftingRecipe> recipe) {
        return recipe.value().canCraftInDimensions(GRID_WIDTH, GRID_HEIGHT);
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

    // IRecipeTransferHandler

    // JEI 19.57 里旧的 6 参数 [transferRecipe] 是接口唯一的抽象方法。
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
        if (!recipe.canCraftInDimensions(GRID_WIDTH, GRID_HEIGHT) || recipe.getIngredients().isEmpty()) {
            return helper.createInternalError();
        }
        if (getRecipeSlots(menu, holder).size() != PartArcaneCraftingTerminal.GRID_SIZE) {
            return helper.createInternalError();
        }
        var missing = findMissing(menu, recipe);
        boolean craftMissing = missing.anyCraftable() && Screen.hasControlDown();
        if (!doTransfer || (missing.anyCraftable() && !craftMissing)) {
            return missing.anyCraftable()
                    ? new ArcaneCraftingRecipeTransfer.CraftableIngredients(
                            new ArrayList<>(missing.missingSlots()),
                            new ArrayList<>(missing.craftableSlots()),
                            craftMissing)
                    : null;
        }

        NonNullList<ItemStack> templates =
                NonNullList.withSize(PartArcaneCraftingTerminal.GRID_SIZE, ItemStack.EMPTY);
        PacketDistributor.sendToServer(
                new FillCraftingGridFromRecipePacket(holder.id(), templates, craftMissing));
        return null;
    }

    /**
     * 逐味核对：先算身上的，再算网络里现成的，都没有才看网络能不能合成。
     * 索引即配方原料序号，正好对应 JEI 的输入槽顺序，提示就能一格一格指出来。
     */
    private static CraftingTermMenu.MissingIngredientSlots findMissing(MenuArcaneCraftingTerminal menu,
            CraftingRecipe recipe) {
        Set<Integer> missing = new HashSet<>();
        Set<Integer> craftable = new HashSet<>();
        var repo = menu.getClientRepo();
        if (repo == null) {
            return new CraftingTermMenu.MissingIngredientSlots(missing, craftable);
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
        List<Ingredient> ingredients = recipe.getIngredients();
        for (int index = 0; index < ingredients.size(); index++) {
            var ingredient = ingredients.get(index);
            if (ingredient.isEmpty()) {
                continue;
            }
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
                craftable.add(index);
            } else {
                missing.add(index);
            }
        }
        return new CraftingTermMenu.MissingIngredientSlots(missing, craftable);
    }
}
