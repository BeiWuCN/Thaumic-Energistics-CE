package com.beiwu.thaumicenergistics_ce.integration.jei;

import appeng.api.stacks.AEItemKey;
import appeng.core.network.serverbound.FillCraftingGridFromRecipePacket;
import appeng.core.localization.ItemModText;
import appeng.integration.modules.itemlists.TransferHelper;
import appeng.menu.SlotSemantics;
import appeng.menu.me.common.GridInventoryEntry;
import appeng.menu.me.common.IClientRepo;
import appeng.menu.me.items.CraftingTermMenu;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergistics_ce.menu.MenuArcaneCraftingTerminal;
import com.beiwu.thaumicenergistics_ce.part.PartArcaneCraftingTerminal;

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
        NonNullList<ItemStack> templates = NonNullList.withSize(PartArcaneCraftingTerminal.GRID_SIZE, ItemStack.EMPTY);
        List<Integer> missingCells = new ArrayList<>();
        List<Integer> craftableCells = new ArrayList<>();
        Map<AEItemKey, Long> reserved = new HashMap<>();
        List<Slot> grid = getRecipeSlots(menu, holder);
        for (int cell = 0; cell < PartArcaneCraftingTerminal.GRID_SIZE; cell++) {
            List<ItemStack> variants = cell < cells.size() ? cells.get(cell) : List.of();
            ItemStack current = grid.get(cell).getItem();
            var candidates = expandCrystalVariants(variants, repo, player, current);
            ItemStack template;
            if (!current.isEmpty() && candidates.stream()
                    .anyMatch(candidate -> ItemStack.isSameItemSameComponents(candidate, current))) {
                template = current.copyWithCount(1);
            } else {
                template = pickSuppliable(candidates, repo, player, reserved);
                if (!template.isEmpty()) {
                    reserved.merge(AEItemKey.of(template), 1L, Long::sum);
                } else {
                    template = pickCraftable(candidates, repo);
                    if (!template.isEmpty()) {
                        craftableCells.add(cell);
                    }
                }
            }
            templates.set(cell, template);
            if (templates.get(cell).isEmpty() && asksForSomething(variants)) {
                missingCells.add(cell);
            }
        }

        // Ctrl 是 AE2 的「缺料下单」：能合成的格子交给网络，合成不了的留空。
        // 先把修饰键读出来，缺料要不要整次拒绝由它决定。
        boolean craftMissing = !craftableCells.isEmpty() && Screen.hasControlDown();

        // 不按 Ctrl 时，摆不下就整次拒绝，不部分填充：半填的网格看着像是这个终端合成不了，
        // 不像是在说缺料。缺的那几格照 AE2 自己的合成终端那样标红，
        // 文案也取 AE2 自己那句，本仓不留一份平行措辞。
        if (!missingCells.isEmpty() && !craftMissing) {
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
        if (!doTransfer || (!craftableCells.isEmpty() && !craftMissing)) {
            if (craftableCells.isEmpty() && missingCells.isEmpty()) {
                return null;
            }
            return new CraftableIngredients(missingCells, craftableCells, craftMissing);
        }

        // 不传配方 id：配方不在原版管理器里，只能走数据包的模板路径。
        PacketDistributor.sendToServer(new FillCraftingGridFromRecipePacket(null, templates, craftMissing));
        // 水晶槽与修饰键无关：Ctrl 只决定缺料是下单还是报错，摆得下的照旧先摆上。
        // 少了这一步，Ctrl 路径第一次合成会因为晶体槽空而失败。
        if (maxTransfer) {
            menu.fillRecipeMax(holder.id().toString());
        } else {
            menu.fillRecipeCrystals(holder.id().toString());
        }
        return null;
    }

    // ---- templates -----------------------------------------------------

    /**
     * 一个格子的模板：背后供给最多的变体，标签第一个成员没库存也能转移。
     * 没东西能供给这个格子时为空。
     */
    private static ItemStack pickSuppliable(List<ItemStack> variants, @Nullable IClientRepo repo,
            Player player, Map<AEItemKey, Long> reserved) {
        ItemStack best = ItemStack.EMPTY;
        long bestSupply = 0;
        for (ItemStack variant : variants) {
            if (variant.isEmpty()) {
                continue;
            }
            long supply = supplyOf(variant, repo, player) - reserved.getOrDefault(AEItemKey.of(variant), 0L);
            if (supply > bestSupply) {
                best = variant.copyWithCount(1);
                bestSupply = supply;
            }
        }
        return best;
    }

    /**
     * 转移按钮的提示与着色。
     * 着色与角标照 AE2 自家的终端：真缺的格子红、可下单的蓝、按钮角上标还缺几味；
     * 文案直接取 AE2 的 JEI 集成，玩家在两个终端看到的说法一致，本仓不再维护一套平行文案。
     */
    record CraftableIngredients(List<Integer> missing, List<Integer> craftable, boolean craftMissing)
            implements IRecipeTransferError {
        @Override
        public Type getType() {
            return Type.COSMETIC;
        }

        /**
         * 未按 Ctrl 是橙色（还来得及改主意），按下后转蓝（这次会向网络下单）。
         * 取值来自 AE2 的按钮色常量：JEI 对 COSMETIC 按钮是在画完按钮之后整块 fill，
         * AE2 的常量带 0x80 透明度，不会把底图和箭头盖成色块。
         */
        @Override
        public int getButtonHighlightColor() {
            return craftMissing ? TransferHelper.BLUE_PLUS_BUTTON_COLOR : TransferHelper.ORANGE_PLUS_BUTTON_COLOR;
        }

        /** 逐格着色，坐标系与 AE2 一样先平移到配方原点。 */
        @Override
        public void showError(GuiGraphics graphics, int mouseX, int mouseY,
                IRecipeSlotsView slots, int recipeX, int recipeY) {
            List<IRecipeSlotView> views = slots.getSlotViews(RecipeIngredientRole.INPUT);
            PoseStack pose = graphics.pose();
            pose.pushPose();
            pose.translate(recipeX, recipeY, 0);
            for (int cell : missing) {
                highlight(views, cell, graphics, TransferHelper.RED_SLOT_HIGHLIGHT_COLOR);
            }
            for (int cell : craftable) {
                highlight(views, cell, graphics, TransferHelper.BLUE_SLOT_HIGHLIGHT_COLOR);
            }
            pose.popPose();
        }

        /** 按钮角上的数字：还没填上的格子数，AE2 也是这个口径。 */
        @Override
        public int getMissingCountHint() {
            return missing.size() + craftable.size();
        }

        @Override
        public void getTooltip(ITooltipBuilder tooltip) {
            tooltip.addAll(TransferHelper.createCraftingTooltip(
                    new CraftingTermMenu.MissingIngredientSlots(
                            new HashSet<>(missing), new HashSet<>(craftable)),
                    craftMissing, true));
        }

        private static void highlight(List<IRecipeSlotView> views, int cell, GuiGraphics graphics, int color) {
            if (cell < views.size()) {
                views.get(cell).drawHighlight(graphics, color);
            }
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
            List<ItemStack> variants, @Nullable IClientRepo repo, Player player, ItemStack current) {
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
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (crystal.test(stack)) {
                expanded.add(stack);
            }
        }
        return expanded;
    }

    /** 网络对这个确切物品报的数量，加玩家身上带的。 */
    private static long supplyOf(ItemStack variant, @Nullable IClientRepo repo, Player player) {
        long supply = 0;
        AEItemKey wanted = AEItemKey.of(variant);
        if (repo != null && wanted != null) {
            for (GridInventoryEntry entry : repo.getByIngredient(Ingredient.of(variant))) {
                if (wanted.equals(entry.getWhat())) {
                    supply += entry.getStoredAmount();
                }
            }
        }
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack carried = player.getInventory().getItem(slot);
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
