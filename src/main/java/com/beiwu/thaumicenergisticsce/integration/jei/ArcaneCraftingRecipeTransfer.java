package com.beiwu.thaumicenergisticsce.integration.jei;

import appeng.api.stacks.AEItemKey;
import appeng.core.localization.ItemModText;
import appeng.core.network.serverbound.FillCraftingGridFromRecipePacket;
import appeng.integration.modules.itemlists.TransferHelper;
import appeng.menu.SlotSemantics;
import appeng.menu.me.common.GridInventoryEntry;
import appeng.menu.me.common.IClientRepo;
import appeng.menu.me.items.CraftingTermMenu;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergisticsce.menu.MenuArcaneCraftingTerminal;
import com.beiwu.thaumicenergisticsce.part.PartArcaneCraftingTerminal;

/**
 * 用奥术工作台配方填奥术合成终端的合成网格。
 * 用 Thaumaturge 自己的分类，玩家才会在惯常位置找到按钮；槽位来自 SlotSemantics。
 * 不传配方 id：奥术配方不在原版配方管理器里。
 * 每个格子的模板取背后有库存的那个变体，不取配方首先列出的那个，
 * 数据包自己解析模板，不会知道原料原本是个标签。
 * 一个处理器服务两个终端，JEI 只按容器类与配方类型索引。
 */
public class ArcaneCraftingRecipeTransfer
        implements IRecipeTransferInfo<MenuArcaneCraftingTerminal, RecipeHolder<?>>,
                IRecipeTransferHandler<MenuArcaneCraftingTerminal, RecipeHolder<?>> {

    private final IRecipeTransferHandlerHelper helper;

    public ArcaneCraftingRecipeTransfer(IRecipeTransferHandlerHelper helper) {
        this.helper = helper;
    }

    // ---- IRecipeTransferInfo -------------------------------------------

    @Override
    public Class<? extends MenuArcaneCraftingTerminal> getContainerClass() {
        return MenuArcaneCraftingTerminal.class;
    }

    /**
     * 这个菜单类的任意菜单类型：有线与无线终端共用它，
     * 只写一个菜单类型会让另一个没转移按钮。
     */
    @Override
    public Optional<MenuType<MenuArcaneCraftingTerminal>> getMenuType() {
        return Optional.empty();
    }

    @Override
    public RecipeType<RecipeHolder<?>> getRecipeType() {
        return ArcaneJeiRecipeType.arcane();
    }

    @Override
    public boolean canHandle(MenuArcaneCraftingTerminal menu, RecipeHolder<?> recipe) {
        return ArcaneRecipeTypes.fitsGrid(recipe);
    }

    @Override
    public List<Slot> getRecipeSlots(MenuArcaneCraftingTerminal menu, RecipeHolder<?> recipe) {
        List<Slot> grid = menu.getSlots(SlotSemantics.CRAFTING_GRID);
        return grid.size() == PartArcaneCraftingTerminal.GRID_SIZE ? grid : List.of();
    }

    @Override
    public List<Slot> getInventorySlots(MenuArcaneCraftingTerminal menu, RecipeHolder<?> recipe) {
        return menu.getSlots(SlotSemantics.PLAYER_INVENTORY);
    }

    // ---- IRecipeTransferHandler ----------------------------------------

    // JEI 19.57 里这个 6 参数的 [transferRecipe] 是接口唯一的抽象方法。
    @Override
    @SuppressWarnings("removal")
    public @Nullable IRecipeTransferError transferRecipe(
            MenuArcaneCraftingTerminal menu,
            RecipeHolder<?> holder,
            IRecipeSlotsView display,
            Player player,
            boolean maxTransfer,
            boolean doTransfer) {
        List<List<ItemStack>> cells = ArcaneRecipeTypes.cellsFor(holder);
        if (cells == null) {
            return helper.createInternalError();
        }
        if (getRecipeSlots(menu, holder).size() != PartArcaneCraftingTerminal.GRID_SIZE) {
            return helper.createInternalError();
        }

        // 每格一个模板，选玩家或网络供得上的变体：
        // 数据包的模板路径不认识标签，标签的第一个成员常常正是没库存的那个。
        IClientRepo repo = menu.getClientRepo();
        List<ItemStack> availableItems = new ArrayList<>();
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.isEmpty() && !menu.isPlayerInventorySlotLocked(slot)) {
                availableItems.add(stack);
            }
        }
        NonNullList<ItemStack> templates = NonNullList.withSize(PartArcaneCraftingTerminal.GRID_SIZE, ItemStack.EMPTY);
        List<Integer> missingCells = new ArrayList<>();
        List<Integer> craftableCells = new ArrayList<>();
        List<Slot> grid = getRecipeSlots(menu, holder);
        List<List<ItemStack>> candidatesByCell = new ArrayList<>(grid.size());
        NonNullList<ItemStack> craftableByCell = NonNullList.withSize(grid.size(), ItemStack.EMPTY);
        Map<AEItemKey, Long> supplies = new HashMap<>();
        for (int cell = 0; cell < grid.size(); cell++) {
            List<ItemStack> variants = cell < cells.size() ? cells.get(cell) : List.of();
            ItemStack current = grid.get(cell).getItem();
            var candidates = expandCrystalVariants(variants, repo, availableItems, current);
            candidatesByCell.add(candidates);
            if (!current.isEmpty() && accepts(candidates, current)) {
                templates.set(cell, current.copyWithCount(1));
                continue;
            }
            craftableByCell.set(cell, pickCraftable(candidates, repo));
            for (ItemStack candidate : candidates) {
                if (!candidate.isEmpty()) {
                    supplies.computeIfAbsent(AEItemKey.of(candidate), key -> supplyOf(candidate, repo, availableItems));
                }
            }
        }

        List<ItemStack> stock = new ArrayList<>();
        supplies.forEach((key, count) -> {
            for (int unit = 0; unit < Math.min(count, grid.size()); unit++) {
                stock.add(key.toStack());
            }
        });
        var matching = new IngredientStockMatching(stock,
                (cell, stack) -> accepts(candidatesByCell.get(cell), stack));
        for (int cell = 0; cell < grid.size(); cell++) {
            if (templates.get(cell).isEmpty() && asksForSomething(candidatesByCell.get(cell))
                    && craftableByCell.get(cell).isEmpty() && !matching.assign(cell)) {
                missingCells.add(cell);
            }
        }
        for (int cell = 0; cell < grid.size(); cell++) {
            if (!templates.get(cell).isEmpty()) {
                continue;
            }
            ItemStack craftable = craftableByCell.get(cell);
            if (!craftable.isEmpty() && !matching.assign(cell)) {
                craftableCells.add(cell);
                templates.set(cell, craftable);
            }
        }
        for (int cell = 0; cell < grid.size(); cell++) {
            ItemStack assigned = matching.assignedStack(cell);
            if (!assigned.isEmpty()) {
                templates.set(cell, assigned.copyWithCount(1));
            }
        }

        if (!missingCells.isEmpty()) {
            List<IRecipeSlotView> inputs = display.getSlotViews(RecipeIngredientRole.INPUT);
            List<IRecipeSlotView> highlight = new ArrayList<>(missingCells.size());
            for (int cell : missingCells) {
                if (cell < inputs.size()) {
                    highlight.add(inputs.get(cell));
                }
            }
            Component message = ItemModText.NO_ITEMS.text();
            return highlight.isEmpty()
                    ? helper.createUserErrorWithTooltip(message)
                    : helper.createUserErrorForMissingSlots(message, highlight);
        }
        boolean craftMissing = !craftableCells.isEmpty() && controlDown();
        if (!doTransfer || (!craftableCells.isEmpty() && !craftMissing)) {
            return craftableCells.isEmpty() ? null
                    : new CraftableIngredients(Set.copyOf(craftableCells), craftMissing, true);
        }

        // 不传配方 id：配方不在原版管理器里，只能走数据包的模板路径。
        if (craftMissing) {
            menu.queueRecipeCrystals(holder.id().toString());
        }
        PacketDistributor.sendToServer(new FillCraftingGridFromRecipePacket(null, templates, craftMissing));
        if (!craftMissing) {
            if (maxTransfer) {
                menu.fillRecipeMax(holder.id().toString());
            } else {
                menu.fillRecipeCrystals(holder.id().toString());
            }
        }
        return null;
    }

    // ---- templates -----------------------------------------------------

    /**
     * 一个格子的模板：背后供给最多的变体，标签第一个成员没库存也能转移。
     * 没东西能供给这个格子时为空。
     */
    private static boolean accepts(List<ItemStack> candidates, ItemStack stack) {
        return candidates.stream().anyMatch(candidate -> ItemStack.isSameItemSameComponents(candidate, stack));
    }

    static boolean controlDown() {
        return Screen.hasControlDown();
    }

    record CraftableIngredients(Set<Integer> slots, boolean craftMissing, boolean showGridHighlights)
            implements IRecipeTransferError {
        @Override
        public Type getType() {
            return Type.COSMETIC;
        }

        @Override
        public int getButtonHighlightColor() {
            return craftMissing ? TransferHelper.BLUE_PLUS_BUTTON_COLOR : TransferHelper.ORANGE_PLUS_BUTTON_COLOR;
        }

        @Override
        public int getMissingCountHint() {
            return slots.size();
        }

        @Override
        public void showError(GuiGraphics graphics, int mouseX, int mouseY,
                IRecipeSlotsView recipe, int recipeX, int recipeY) {
            if (!showGridHighlights) {
                return;
            }
            var inputs = recipe.getSlotViews(RecipeIngredientRole.INPUT);
            var pose = graphics.pose();
            pose.pushPose();
            pose.translate(recipeX, recipeY, 0);
            for (int slot : slots) {
                if (slot < inputs.size()) {
                    inputs.get(slot).drawHighlight(graphics, TransferHelper.BLUE_SLOT_HIGHLIGHT_COLOR);
                }
            }
            pose.popPose();
        }

        @Override
        public void getTooltip(ITooltipBuilder tooltip) {
            tooltip.addAll(TransferHelper.createCraftingTooltip(
                    new CraftingTermMenu.MissingIngredientSlots(Set.of(), slots), craftMissing, true));
        }
    }

    private static ItemStack pickCraftable(List<ItemStack> variants, @Nullable IClientRepo repo) {
        if (repo != null) {
            for (ItemStack variant : variants) {
                if (!variant.isEmpty() && repo.getByIngredient(Ingredient.of(variant)).stream()
                        .anyMatch(entry -> entry.isCraftable() && entry.getWhat().equals(AEItemKey.of(variant)))) {
                    return variant.copyWithCount(1);
                }
            }
        }
        return ItemStack.EMPTY;
    }

    private static List<ItemStack> expandCrystalVariants(
            List<ItemStack> variants, @Nullable IClientRepo repo, List<ItemStack> availableItems, ItemStack current) {
        if (variants.stream().noneMatch(stack -> stack.is(TTItems.ESSENTIA_CRYSTAL.get())
                && !stack.has(TTDataComponents.CRYSTAL_ASPECT.get()))) {
            return variants;
        }
        var expanded = new ArrayList<>(variants);
        if (current.is(TTItems.ESSENTIA_CRYSTAL.get()) && current.has(TTDataComponents.CRYSTAL_ASPECT.get())) {
            expanded.add(current);
        }
        Ingredient crystal = Ingredient.of(TTItems.ESSENTIA_CRYSTAL.get());
        if (repo != null) {
            for (GridInventoryEntry entry : repo.getByIngredient(crystal)) {
                if (entry.getWhat() instanceof AEItemKey key) {
                    expanded.add(key.toStack());
                }
            }
        }
        for (ItemStack stack : availableItems) {
            if (crystal.test(stack)) {
                expanded.add(stack);
            }
        }
        return expanded;
    }

    /** 网络对这个确切物品报的数量，加玩家身上带的。 */
    private static long supplyOf(ItemStack variant, @Nullable IClientRepo repo, List<ItemStack> availableItems) {
        long supply = 0;
        AEItemKey wanted = AEItemKey.of(variant);
        if (repo != null && wanted != null) {
            for (GridInventoryEntry entry : repo.getByIngredient(Ingredient.of(variant))) {
                if (wanted.equals(entry.getWhat())) {
                    supply += entry.getStoredAmount();
                }
            }
        }
        for (ItemStack carried : availableItems) {
            if (ItemStack.isSameItemSameComponents(carried, variant)) {
                supply += carried.getCount();
            }
        }
        return supply;
    }

    /** 这个格子要不要东西：布局里的空格子不能读成缺料。 */
    private static boolean asksForSomething(List<ItemStack> variants) {
        for (ItemStack variant : variants) {
            if (!variant.isEmpty()) {
                return true;
            }
        }
        return false;
    }
}
