package com.beiwu.thaumicenergisticsce.menu;

import com.beiwu.thaumicenergisticsce.config.ThEConfig;

import appeng.api.config.Actionable;
import appeng.api.implementations.menuobjects.IPortableTerminal;
import appeng.api.inventories.InternalInventory;
import appeng.api.networking.IGridNode;
import appeng.api.networking.energy.IEnergySource;
import appeng.api.networking.security.IActionHost;
import appeng.api.storage.ITerminalHost;
import appeng.api.storage.StorageHelper;
import appeng.api.stacks.AEItemKey;
import appeng.util.inv.PlayerInternalInventory;
import appeng.helpers.ICraftingGridMenu;
import appeng.menu.SlotSemantic;
import appeng.menu.guisync.ClientActionKey;
import net.minecraft.network.codec.ByteBufCodecs;
import appeng.menu.SlotSemantics;
import com.beiwu.thaumicenergisticsce.registry.TECEItems;
import appeng.menu.guisync.GuiSync;
import appeng.util.inv.AppEngInternalInventory;
import appeng.util.inv.InternalInventoryHost;
import appeng.util.inv.filter.IAEItemFilter;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.recipe.ArcaneCraftCost;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergisticsce.recipe.arcane.ArcaneTerminalHost;
import com.beiwu.thaumicenergisticsce.compat.thaumaturge.TcWorkbench;
import com.beiwu.thaumicenergisticsce.menu.slot.ArcaneCraftingResultSlot;
import com.beiwu.thaumicenergisticsce.network.ArcaneCraftCostPayload;
import com.beiwu.thaumicenergisticsce.part.PartArcaneCraftingTerminal;

public class MenuArcaneCraftingTerminal extends MenuEssentiaTerminalBase
        implements ICraftingGridMenu, InternalInventoryHost {

    public static final int GRID_SIZE = PartArcaneCraftingTerminal.GRID_SIZE;

    public static final SlotSemantic CRYSTALS_LEFT =
            SlotSemantics.register("THAUMICENERGISTICS_CRYSTALS_LEFT", true);

    public static final SlotSemantic CRYSTALS_RIGHT =
            SlotSemantics.register("THAUMICENERGISTICS_CRYSTALS_RIGHT", true);

    private final @Nullable PartArcaneCraftingTerminal part;

    private final AppEngInternalInventory gridFallback = new AppEngInternalInventory(this, GRID_SIZE);

    private final AppEngInternalInventory wandFallback = new AppEngInternalInventory(this, 1);

    private final AppEngInternalInventory crystalFallback =
            new AppEngInternalInventory(this, PartArcaneCraftingTerminal.CRYSTAL_SLOTS);

    private final InternalInventory craftingGrid;

    private final InternalInventory wandInventory;

    private final InternalInventory crystals;

    private final @Nullable IEnergySource auraPayer;

    private @Nullable ArcaneCraftingResultSlot resultSlot;

    private final ArcaneTerminalRuntime runtime = new ArcaneTerminalRuntime();
    private int craftInputSignature = -1;
    private boolean lastConnected;

    @GuiSync(111)
    public boolean essentiaAccessEnabled = ThEConfig.ARCANE_ESSENTIA_ACCESS.get();

    private final ArcaneTerminalUpgrades upgrades;

    public void updateUpgradeSlotVisibility() {
        upgrades.updateVisibility(getSlots(SlotSemantics.UPGRADE), essentiaAccessEnabled);
    }

    @GuiSync(110)
    public int availableAuraVis;

    @appeng.menu.guisync.GuiSync(112)
    public boolean crystalFirst = true;
    @appeng.menu.guisync.GuiSync(113)
    public int requiredAuraVis;

    @appeng.menu.guisync.GuiSync(114)
    public int auraDiscountPercent;

    private static final String CRYSTAL_FIRST_PREFERENCE = "thaumicenergisticsce:arcane_crystal_first";
    private static final ClientActionKey<String> ACTION_FILL_RECIPE_MAX = new ClientActionKey<>("fillRecipeMax");
    private final ArcaneRecipeFill recipeFill = new ArcaneRecipeFill(this);
    private static final ClientActionKey<String> ACTION_QUEUE_CRYSTALS = new ClientActionKey<>("queueRecipeCrystals");
    private static final ClientActionKey<String> ACTION_FILL_CRYSTALS = new ClientActionKey<>("fillRecipeCrystals");
    private static final ClientActionKey<Void> ACTION_TOGGLE_PAYMENT = new ClientActionKey<>("togglePayment");
    private static final ClientActionKey<Void> ACTION_RETURN_TO_NETWORK = new ClientActionKey<>("returnToNetwork");
    private static final ClientActionKey<Void> ACTION_RETURN_TO_INVENTORY = new ClientActionKey<>("returnToInventory");

    /** 上次说「替身槽位不收东西」的时刻。初值 -100 让第一次点击就能出声，之后两秒一次。 */
    private int lastPlaceholderRefusal = -100;

    public MenuArcaneCraftingTerminal(
            MenuType<?> menuType, int id, Inventory playerInventory, ITerminalHost host) {
        super(menuType, id, playerInventory, host, false);
        this.upgrades = new ArcaneTerminalUpgrades(host);
        updateUpgradeSlotVisibility();
        this.part = host instanceof ArcaneTerminalHost arcane ? arcane.arcaneTerminal() : null;
        this.auraPayer = host instanceof IPortableTerminal portable ? portable : null;
        var wireless = host instanceof com.beiwu.thaumicenergisticsce.item.WirelessArcaneCraftingHost handheld ? handheld : null;
        this.craftingGrid = wireless != null ? wireless.craftingGrid() : part == null ? gridFallback : part.craftingGrid();
        this.wandInventory = wireless != null ? wireless.wandInventory() : part == null ? wandFallback : part.wandInventory();
        this.crystals = wireless != null ? wireless.crystalInventory() : part == null ? crystalFallback : part.crystalInventory();

        Player menuOwner = playerInventory.player;
        IAEItemFilter placeholdersTakeNothing = new IAEItemFilter() {
            @Override
            public boolean allowInsert(InternalInventory inventory, int slot, ItemStack stack) {
                refusePlaceholderInsert(menuOwner);
                return false;
            }
        };
        gridFallback.setFilter(placeholdersTakeNothing);
        crystalFallback.setFilter(placeholdersTakeNothing);
        wandFallback.setFilter(placeholdersTakeNothing);

        ArcaneTerminalSlots.add((slot, semantic) -> addSlot(slot, semantic), craftingGrid, wandInventory, crystals);

        this.resultSlot = new ArcaneCraftingResultSlot(
                playerInventory.player,
                getActionSource(),
                energySource,
                storage,
                craftingGrid,
                this,
                part);
        addSlot(resultSlot, SlotSemantics.CRAFTING_RESULT);
        ArcaneTerminalSlots.positionResult(resultSlot);

        createPlayerInventorySlots(playerInventory);
        if (playerInventory.player instanceof ServerPlayer server) {
            var preferences = server.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
            crystalFirst = preferences.map(tag -> tag.getBooleanOr(CRYSTAL_FIRST_PREFERENCE, true)).orElse(true);
        }

        resultSlot.refresh();
        registerClientAction(ACTION_TOGGLE_PAYMENT, this::togglePaymentSource);
        registerClientAction(ACTION_QUEUE_CRYSTALS, ByteBufCodecs.STRING_UTF8, this::queueRecipeCrystals);
        registerClientAction(ACTION_FILL_CRYSTALS, ByteBufCodecs.STRING_UTF8, this::fillRecipeCrystals);
        registerClientAction(ACTION_FILL_RECIPE_MAX, ByteBufCodecs.STRING_UTF8, this::fillRecipeMax);
        registerClientAction(ACTION_RETURN_TO_NETWORK, () -> returnCraftingGrid(true));
        registerClientAction(ACTION_RETURN_TO_INVENTORY, () -> returnCraftingGrid(false));
    }

    @Override
    public IGridNode getGridNode() {
        return getHost() instanceof IActionHost actionHost ? actionHost.getActionableNode() : null;
    }

    @Override
    public void startAutoCrafting(List<AutoCraftEntry> entries) {
        if (getPlayer() instanceof ServerPlayer player && player.containerMenu == this
                && isValidMenu() && stillValid(player) && canCraft()) {
            recipeFill.track(player, entries);
            appeng.menu.me.crafting.CraftConfirmMenu.openWithCraftingList(
                    getActionHost(), player, getLocator(), entries);
        }
    }

    @Override
    public InternalInventory getCraftingMatrix() {
        return craftingGrid;
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        if (resultSlot != null) {
            resultSlot.refresh();
        }
    }

    public boolean connectionUnchanged() {
        return isClientSide() || getHost().getLinkStatus().connected();
    }

    private boolean canKeepMenuOpen() {
        return upgrades.wireless() || connectionUnchanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return canKeepMenuOpen() && super.stillValid(player);
    }

    @Override
    public void clicked(int slotId, int button, net.minecraft.world.inventory.ContainerInput input, Player player) {
        if (!canKeepMenuOpen()) {
            player.closeContainer();
            return;
        }
        super.clicked(slotId, button, input, player);
    }

    @Override
    public void broadcastChanges() {
        if (!canKeepMenuOpen()) {
            getPlayer().closeContainer();
            return;
        }
        if (!isClientSide()) {
            essentiaAccessEnabled = ThEConfig.ARCANE_ESSENTIA_ACCESS.get();
            var node = getGridNode();
            runtime.chargeWand(getPlayer(), node == null ? null : node.getGrid(), part, auraPayer, visCard(), wandInventory);
        }
        updateUpgradeSlotVisibility();
        refreshAvailableAura();
        super.broadcastChanges();
        recipeFill.completeQueuedCrystalFill();
        if (resultSlot == null) {
            return;
        }
        boolean connected = canCraft();
        int signature = craftInputSignature();
        if (signature != craftInputSignature || connected != lastConnected) {
            lastConnected = connected;
            craftInputSignature = signature;
            resultSlot.refresh();
        }
    }

    public void refreshAvailableAura() {
        if (!isClientSide()) availableAuraVis = runtime.availableAura(getPlayer(), upgrades.wireless(), part, !visCard().isEmpty());
    }

    public void fillRecipeMax(String recipeId) {
        if (isClientSide()) {
            sendClientAction(ACTION_FILL_RECIPE_MAX, recipeId);
        } else {
            recipeFill.cancelQueuedCrystalFill();
            recipeFill.fillRecipeMax(recipeId);
        }
    }

    public void queueRecipeCrystals(String recipeId) {
        if (isClientSide()) {
            sendClientAction(ACTION_QUEUE_CRYSTALS, recipeId);
        } else {
            recipeFill.queueRecipeCrystals(recipeId);
        }
    }

    public void fillRecipeCrystals(String recipeId) {
        if (isClientSide()) {
            sendClientAction(ACTION_FILL_CRYSTALS, recipeId);
        } else {
            recipeFill.cancelQueuedCrystalFill();
            recipeFill.fillRecipeCrystals(recipeId, 1);
        }
    }

    long extractIngredient(AEItemKey key, long amount, Actionable mode) {
        return StorageHelper.poweredExtraction(energySource, storage, key, amount, getActionSource(), mode);
    }

    public void returnCraftingGrid(boolean toNetwork) {
        if (isClientSide()) {
            sendClientAction(toNetwork ? ACTION_RETURN_TO_NETWORK : ACTION_RETURN_TO_INVENTORY);
            return;
        }
        if (!isValidMenu() || !stillValid(getPlayer()) || (toNetwork && !canCraft())) {
            return;
        }

        recipeFill.cancelQueuedCrystalFill();
        var playerInventory = new PlayerInternalInventory(getPlayerInventory());
        boolean movedAny = returnSlots(craftingGrid, playerInventory, toNetwork);
        movedAny |= returnSlots(crystals, playerInventory, toNetwork);
        if (movedAny) {
            broadcastChanges();
        }
    }

    private boolean returnSlots(InternalInventory source, PlayerInternalInventory playerInventory, boolean toNetwork) {
        boolean movedAny = false;
        for (int slot = 0; slot < source.size(); slot++) {
            ItemStack stack = source.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }

            ItemStack remaining;
            if (toNetwork) {
                var key = AEItemKey.of(stack);
                if (key == null) {
                    continue;
                }
                long moved = StorageHelper.poweredInsert(energySource, storage, key, stack.getCount(), getActionSource());
                remaining = stack.copyWithCount(stack.getCount() - (int) moved);
            } else {
                remaining = playerInventory.addItems(stack.copy());
            }

            if (remaining.getCount() != stack.getCount()) {
                source.setItemDirect(slot, remaining);
                movedAny = true;
            }
        }
        return movedAny;
    }

    public void togglePaymentSource() {
        if (isClientSide()) {
            sendClientAction(ACTION_TOGGLE_PAYMENT);
            return;
        }
        if (!(getPlayer() instanceof ServerPlayer server) || !isValidMenu() || !stillValid(server)) {
            return;
        }
        crystalFirst = !crystalFirst;
        var data = server.getPersistentData();
        var preferences = data.getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
        preferences.putBoolean(CRYSTAL_FIRST_PREFERENCE, crystalFirst);
        data.put(Player.PERSISTED_NBT_TAG, preferences);
        resultSlot.refresh();
        broadcastChanges();
    }

    private int craftInputSignature() {
        var node = getGridNode();
        return 31 * runtime.inputSignature(getPlayer(), node == null ? null : node.getGrid(),
                craftingGrid, crystals, wandInventory, visCard(), availableAuraVis)
                + Boolean.hashCode(crystalFirst);
    }

    public boolean canCraft() {
        return getLinkStatus().connected();
    }

    public @Nullable PartArcaneCraftingTerminal part() {
        return part;
    }

    public @Nullable ArcaneCraftingResultSlot resultSlot() {
        return resultSlot;
    }

    public @Nullable IEnergySource auraPayer() {
        return auraPayer;
    }

    public static ResourceKey<IAspect> aspectOf(int crystalIndex) {
        return TcWorkbench.primalAt(crystalIndex);
    }

    public List<Slot> crystalSlots() {
        List<Slot> slots = new ArrayList<>(PartArcaneCraftingTerminal.CRYSTAL_SLOTS);
        slots.addAll(getSlots(CRYSTALS_LEFT));
        slots.addAll(getSlots(CRYSTALS_RIGHT));
        return slots;
    }

    public InternalInventory crystalInventory() { return crystals; }
    public InternalInventory wandInventory() { return wandInventory; }

    public @Nullable Slot wandSlot() {
        List<Slot> slots = getSlots(SlotSemantics.STORAGE);
        return slots.isEmpty() ? null : slots.getFirst();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot source = slots.get(index);
        ItemStack stack = source.getItem();
        if (!isPlayerSideSlot(source) || !stack.is(TECEItems.VIS_CONNECTION_CARD.get())) {
            return super.quickMoveStack(player, index);
        }
        if (isClientSide() || !source.mayPickup(player)) {
            return ItemStack.EMPTY;
        }

        // A rejected card must not fall through to AE2's general slot search.
        for (Slot slot : getSlots(SlotSemantics.UPGRADE)) {
            if (slot.isActive() && !slot.hasItem() && slot.mayPlace(stack)) {
                ItemStack card = stack.copyWithCount(1);
                slot.safeInsert(card.copy());
                if (ItemStack.matches(slot.getItem(), card)) {
                    source.remove(1);
                    break;
                }
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    protected int transferStackToMenu(ItemStack stack) {
        ItemStack remaining = stack.copy();
        Slot wand = wandSlot();
        if (wand != null && wand.isActive()) {
            remaining = wand.safeInsert(remaining);
        }
        for (Slot crystal : crystalSlots()) {
            if (remaining.isEmpty()) {
                break;
            }
            if (crystal.isActive()) {
                remaining = crystal.safeInsert(remaining);
            }
        }
        int inserted = stack.getCount() - remaining.getCount();
        return inserted + (remaining.isEmpty() ? 0 : super.transferStackToMenu(remaining));
    }

    public void clearCraftCost() {
        sendCraftCost(null, 0);
    }

    public void sendCraftCost(@Nullable ArcaneCraftCost cost, int discountPercent) {
        auraDiscountPercent = discountPercent;
        requiredAuraVis = cost == null ? 0 : cost.auraVis();
        if (isClientSide()) {
            return;
        }
        sendPacketToClient(cost == null
                ? ArcaneCraftCostPayload.none(containerId)
                : ArcaneCraftCostPayload.of(containerId, cost.wandCentivis(), cost.crystalsNeeded()));
    }

    @Override
    protected boolean essentiaAccessGranted() {
        return (isClientSide() ? essentiaAccessEnabled : ThEConfig.ARCANE_ESSENTIA_ACCESS.get())
                && upgrades.hasEssentiaCard();
    }

    public boolean hasEssentiaAccessCard() {
        return essentiaAccessGranted();
    }

    public ItemStack visCard() { return upgrades.visCard(); }

    public boolean hasVisConnectionCard() {
        return !visCard().isEmpty();
    }

    private void refusePlaceholderInsert(Player player) {
        if (!(player instanceof ServerPlayer server) || server.tickCount - lastPlaceholderRefusal < 40) {
            return;
        }
        lastPlaceholderRefusal = server.tickCount;
        server.sendOverlayMessage(
                Component.translatable("gui.thaumicenergisticsce.arcane_terminal.not_linked"));
    }

    @Override
    public void saveChangedInventory(AppEngInternalInventory inventory) {
    }

}
