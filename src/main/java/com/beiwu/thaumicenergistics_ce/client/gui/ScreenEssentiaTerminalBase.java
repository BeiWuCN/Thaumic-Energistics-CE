package com.beiwu.thaumicenergistics_ce.client.gui;

import appeng.client.gui.me.common.MEStorageScreen;
import appeng.client.gui.me.common.RepoSlot;
import appeng.helpers.InventoryAction;
import appeng.client.gui.style.ScreenStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import com.beiwu.thaumicenergistics_ce.integration.ae2.essentia.EssentiaFillHelper;
import com.beiwu.thaumicenergistics_ce.integration.ae2.AEssentiaKey;
import com.beiwu.thaumicenergistics_ce.menu.MenuEssentiaTerminalBase;
import com.beiwu.thaumicenergistics_ce.menu.slot.ContainerSlot;
import com.beiwu.thaumicenergistics_ce.network.EssentiaDepositPayload;
import com.beiwu.thaumicenergistics_ce.network.EssentiaFillPayload;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public abstract class ScreenEssentiaTerminalBase<M extends MenuEssentiaTerminalBase>
        extends MEStorageScreen<M> {

    protected ScreenEssentiaTerminalBase(
            M menu, Inventory playerInventory, Component title, ScreenStyle style) {
        super(menu, playerInventory, title, style);
    }

    @Override
    protected void updateBeforeRender() {
        menu.updateWirelessEssentiaUpgradeSlots();
        if (menu instanceof com.beiwu.thaumicenergistics_ce.menu.MenuArcaneCraftingTerminal arcane) {
            arcane.updateUpgradeSlotVisibility();
        }
        super.updateBeforeRender();
    }

    protected abstract boolean essentiaGesturesAtAll();

    @Override
    public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractContents(graphics, mouseX, mouseY, partialTick);
        Slot hovered = this.hoveredSlot;
        if (hovered == null) {
            return;
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(leftPos, topPos);
        Ae2SlotHighlight.render(graphics, hovered);
        graphics.pose().popMatrix();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (Slot slot : menu.slots) {
            if (slot instanceof RepoSlot repoSlot && isHovering(slot.x, slot.y, 16, 16, event.x(), event.y())) {
                var entry = repoSlot.getEntry();
                if (event.button() == 0 && menu.getCarried().isEmpty() && entry != null
                        && entry.getWhat() instanceof AEssentiaKey && entry.isCraftable()
                        && (isViewOnlyCraftable() || entry.getStoredAmount() == 0)) {
                    menu.handleInteraction(entry.getSerial(), InventoryAction.AUTO_CRAFT);
                    return true;
                }
                break;
            }
        }
        if (!essentiaGesturesAtAll()) {
            return super.mouseClicked(event, doubleClick);
        }
        boolean shift = event.hasShiftDown();
        if (event.button() == 0 && handleLeftClick(shift)) {
            return true;
        }
        if (event.button() == 1 && handleRightClick(shift)) {
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    protected void slotClicked(Slot slot, int slotId, int mouseButton, ContainerInput type) {
        if (essentiaGesturesAtAll() && slot instanceof RepoSlot && cursorIsContainer()
                && type != ContainerInput.QUICK_MOVE) {
            return;
        }
        super.slotClicked(slot, slotId, mouseButton, type);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (essentiaGesturesAtAll() && cursorIsContainer()) {
            if (hoveredSlot instanceof RepoSlot repoSlot
                    && repoSlot.getEntry() == null) {
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private boolean handleRightClick(boolean shift) {
        if (shift && hoveredSlot != null && menu.isPlayerSideSlot(hoveredSlot)) {
            ItemStack inSlot = hoveredSlot.getItem();
            if (EssentiaFillHelper.isSupportedContainer(inSlot)) {
                ClientPacketDistributor.sendToServer(new EssentiaDepositPayload(
                        menu.containerId, menu.slots.indexOf(hoveredSlot)));
                return true;
            }
            return false;
        }

        ItemStack container = heldContainer();
        if (container == null) {
            return false;
        }
        if (!(hoveredSlot instanceof RepoSlot)) {
            return false;
        }
        if (EssentiaFillHelper.isContainerEmpty(container)) {
            return false;
        }
        ClientPacketDistributor.sendToServer(new EssentiaDepositPayload(
                menu.containerId, whereHeld()));
        return true;
    }

    private boolean handleLeftClick(boolean shift) {
        ItemStack container = heldContainer();
        if (container == null || !(hoveredSlot instanceof RepoSlot repoSlot)) {
            return false;
        }
        if (!EssentiaFillHelper.isContainerEmpty(container)) {
            return false;
        }
        var entry = repoSlot.getEntry();
        if (entry == null || !(entry.getWhat() instanceof AEssentiaKey key)) {
            return false;
        }
        ClientPacketDistributor.sendToServer(new EssentiaFillPayload(
                menu.containerId, key.getId(), whereHeld(), container, shift));
        return true;
    }

    private boolean cursorIsContainer() {
        ItemStack carried = menu.getCarried();
        return !carried.isEmpty() && EssentiaFillHelper.isSupportedContainer(carried);
    }

    private ItemStack heldContainer() {
        ItemStack carried = menu.getCarried();
        if (!carried.isEmpty()) {
            return EssentiaFillHelper.isSupportedContainer(carried) ? carried : null;
        }
        ItemStack mainHand = menu.getPlayerInventory().player.getMainHandItem();
        return EssentiaFillHelper.isSupportedContainer(mainHand) ? mainHand : null;
    }

    private int whereHeld() {
        return menu.getCarried().isEmpty() ? ContainerSlot.MAIN_HAND : ContainerSlot.CURSOR;
    }
}
