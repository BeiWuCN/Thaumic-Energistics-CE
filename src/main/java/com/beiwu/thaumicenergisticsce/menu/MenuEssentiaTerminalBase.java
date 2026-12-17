package com.beiwu.thaumicenergisticsce.menu;

import appeng.api.storage.ITerminalHost;
import appeng.menu.me.common.MEStorageMenu;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergisticsce.integration.ae2.essentia.EssentiaFillHelper;
import com.beiwu.thaumicenergisticsce.menu.slot.ContainerSlot;
import com.beiwu.thaumicenergisticsce.network.EssentiaTerminalReceiver;

public abstract class MenuEssentiaTerminalBase extends MEStorageMenu implements EssentiaTerminalReceiver {
    public static final appeng.menu.SlotSemantic QUANTUM_SINGULARITY =
            appeng.menu.SlotSemantics.register("THAUMICENERGISTICS_QUANTUM_SINGULARITY", true);

    private void addQuantumSlot(ITerminalHost host) {
        var wtSemantic = com.beiwu.thaumicenergisticsce.integration.ae2wtlib.AE2WTIntegration.singularitySlotSemantic();
        if (wtSemantic != null && host instanceof appeng.api.inventories.ISegmentedInventory segmented) {
            var inventory = segmented.getSubInventory(Identifier.fromNamespaceAndPath("ae2wtlib", "singularity"));
            if (inventory != null && inventory.size() == 1) {
                var slot = new appeng.menu.slot.AppEngSlot(inventory, 0) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return host.getUpgrades().isInstalled(com.beiwu.thaumicenergisticsce.item.QuantumTerminalSupport.card())
                                && com.beiwu.thaumicenergisticsce.item.QuantumTerminalSupport.validSingularity(stack)
                                && super.mayPlace(stack);
                    }
                    @Override
                    public int getMaxStackSize() { return 1; }
                };
                slot.setIcon(appeng.util.Icon.BACKGROUND_SINGULARITY);
                addSlot(slot, wtSemantic);
                return;
            }
        }
        if (!com.beiwu.thaumicenergisticsce.item.QuantumTerminalSupport.enabled()
                || !(host instanceof com.beiwu.thaumicenergisticsce.item.QuantumWirelessTerminalMenuHost<?> quantum)) return;
        var slot = new appeng.menu.slot.AppEngSlot(quantum.singularityInventory(), 0) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return com.beiwu.thaumicenergisticsce.item.QuantumTerminalSupport.validSingularity(stack) && super.mayPlace(stack);
            }
            @Override
            public int getMaxStackSize() { return 1; }
        };
        slot.setIcon(appeng.util.Icon.BACKGROUND_SINGULARITY);
        addSlot(slot, QUANTUM_SINGULARITY);
    }


    public MenuEssentiaTerminalBase(
            MenuType<?> menuType, int id, Inventory playerInventory, ITerminalHost host) {
        super(menuType, id, playerInventory, host);
        addQuantumSlot(host);
    }

    protected MenuEssentiaTerminalBase(MenuType<?> menuType, int id, Inventory playerInventory,
            ITerminalHost host, boolean bindInventory) {
        super(menuType, id, playerInventory, host, bindInventory);
        addQuantumSlot(host);
    }

    @Override
    protected int transferStackToMenu(ItemStack stack) {
        // 升级槽先试：访问卡 shift 点击要落进槽里，直接插进网络存储再让玩家去找就是丢东西。
        var upgradeSlots = getSlots(appeng.menu.SlotSemantics.UPGRADE);
        if (!upgradeSlots.isEmpty()) {
            var upgradeRemaining = stack.copy();
            for (var slot : upgradeSlots) {
                if (slot.isActive() && slot.mayPlace(upgradeRemaining)) {
                    upgradeRemaining = slot.safeInsert(upgradeRemaining);
                }
            }
            int upgradeMoved = stack.getCount() - upgradeRemaining.getCount();
            if (upgradeMoved > 0) {
                return upgradeMoved;
            }
        }
        var slots = getSlots(QUANTUM_SINGULARITY);
        if (slots.isEmpty()) {
            var wtSemantic = com.beiwu.thaumicenergisticsce.integration.ae2wtlib.AE2WTIntegration.singularitySlotSemantic();
            if (wtSemantic != null) slots = getSlots(wtSemantic);
        }
        if (!slots.isEmpty() && com.beiwu.thaumicenergisticsce.item.QuantumTerminalSupport.validSingularity(stack)) {
            var remaining = stack.copy();
            for (var slot : slots) {
                if (slot.isActive()) remaining = slot.safeInsert(remaining);
            }
            return stack.getCount() - remaining.getCount();
        }
        return super.transferStackToMenu(stack);
    }

    public boolean isServerSide() {
        return !isClientSide();
    }

    @Override
    public int containerId() {
        return this.containerId;
    }

    public final boolean essentiaInteractionAllowed() {
        return essentiaAccessGranted();
    }

    protected boolean essentiaAccessGranted() {
        return true;
    }

    @Override
    public boolean fillFromNetwork(Player player, int where, Identifier aspectId, boolean wholeStack) {
        if (!canUseEssentia(player)) {
            return false;
        }
        ItemStack container = containerAt(player, where);
        if (container == null || !EssentiaFillHelper.isSupportedContainer(container)) {
            return false;
        }
        int turns = wholeStack ? container.getCount() : 1;
        boolean moved = false;
        for (int turn = 0; turn < turns; turn++) {
            if (!EssentiaFillHelper.isContainerEmpty(container)) {
                break;
            }
            ItemStack filled = EssentiaFillHelper.fillOneFromNetwork(
                    player.level(), storage, energySource, getActionSource(), player, container, aspectId);
            if (filled.isEmpty()) {
                break;
            }
            if (container.getCount() == 1) {
                if (where == ContainerSlot.CURSOR) {
                    setCarried(filled);
                } else {
                    player.setItemInHand(InteractionHand.MAIN_HAND, filled);
                }
            } else {
                container.shrink(1);
                // Inventory.add can silently discard overflow in creative mode.
                player.getInventory().placeItemBackInInventory(filled);
            }
            moved = true;
        }
        if (moved) {
            broadcastChanges();
        }
        return moved;
    }

    @Override
    public void takeFilledPhial(Player player, Identifier aspectId) {
        if (getCarried().isEmpty() && canUseEssentia(player)) {
            ItemStack result = EssentiaFillHelper.takeFilledPhial(
                    player.level(), storage, energySource, getActionSource(), player, aspectId);
            if (result != null) {
                setCarried(result);
                broadcastChanges();
            }
        }
    }

    @Override
    public void deposit(Player player, int where) {
        if (!canUseEssentia(player)) {
            return;
        }

        if (where >= 0) {
            if (where >= slots.size()) {
                return;
            }
            Slot target = slots.get(where);
            if (!isPlayerSideSlot(target)) {
                return;
            }
            ItemStack inSlot = target.getItem();
            if (!EssentiaFillHelper.isSupportedContainer(inSlot)) {
                return;
            }
            EssentiaFillHelper.DepositResult left = emptyIntoNetwork(inSlot);
            if (left != null) {
                target.set(left.remaining());
                giveOverflow(player, left);
                broadcastChanges();
            }
            return;
        }

        ItemStack container = containerAt(player, where);
        if (container == null || !EssentiaFillHelper.isSupportedContainer(container)) {
            return;
        }
        EssentiaFillHelper.DepositResult left = emptyIntoNetwork(container);
        if (left == null) {
            return;
        }
        if (where == ContainerSlot.CURSOR) {
            setCarried(left.remaining());
        } else {
            player.setItemInHand(InteractionHand.MAIN_HAND, left.remaining());
        }
        giveOverflow(player, left);
        broadcastChanges();
    }

    public EssentiaFillHelper.DepositResult emptyIntoNetwork(ItemStack stack) {
        if (isClientSide() || !essentiaAccessGranted()) {
            return null;
        }
        return EssentiaFillHelper.emptyIntoNetwork(storage, energySource, getActionSource(), stack);
    }

    private static void giveOverflow(Player player, EssentiaFillHelper.DepositResult result) {
        for (ItemStack stack : result.overflow()) {
            player.getInventory().placeItemBackInInventory(stack);
        }
    }

    private boolean canUseEssentia(Player player) {
        return !isClientSide() && player == getPlayer() && player.containerMenu == this
                && isValidMenu() && stillValid(player) && getLinkStatus().connected() && essentiaAccessGranted();
    }

    private @Nullable ItemStack containerAt(Player player, int where) {
        return switch (where) {
            case ContainerSlot.CURSOR -> getCarried();
            case ContainerSlot.MAIN_HAND -> player.getMainHandItem();
            default -> null;
        };
    }
}
