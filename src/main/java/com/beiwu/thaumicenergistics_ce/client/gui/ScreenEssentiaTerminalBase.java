package com.beiwu.thaumicenergistics_ce.client.gui;

import appeng.client.gui.me.common.MEStorageScreen;
import appeng.client.gui.me.common.RepoSlot;
import appeng.helpers.InventoryAction;
import appeng.client.gui.style.ScreenStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import com.beiwu.thaumicenergistics_ce.compat.thaumaturge.TcRegistry;
import com.beiwu.thaumicenergistics_ce.integration.ae2.essentia.EssentiaFillHelper;
import com.beiwu.thaumicenergistics_ce.integration.ae2.AEssentiaKey;
import com.beiwu.thaumicenergistics_ce.menu.MenuEssentiaTerminalBase;
import com.beiwu.thaumicenergistics_ce.menu.slot.ContainerSlot;
import com.beiwu.thaumicenergistics_ce.network.EssentiaDepositPayload;
import com.beiwu.thaumicenergistics_ce.network.EssentiaFillPayload;
import com.beiwu.thaumicenergistics_ce.network.EssentiaPhialTakePayload;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public abstract class ScreenEssentiaTerminalBase<M extends MenuEssentiaTerminalBase>
        extends MEStorageScreen<M> {

    protected ScreenEssentiaTerminalBase(
            M menu, Inventory playerInventory, Component title, ScreenStyle style) {
        super(menu, playerInventory, title, style);
    }

    @Override
    protected void updateBeforeRender() {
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

    private boolean depositPressed;

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 1) depositPressed = false;
        Slot hit = null;
        for (Slot slot : menu.slots) {
            if (slot.isActive() && isHovering(slot.x, slot.y, 16, 16, event.x(), event.y())) {
                hit = slot;
                break;
            }
        }
        var entry = hit instanceof RepoSlot repoSlot ? repoSlot.getEntry() : null;
        boolean essentia = entry != null && entry.getWhat() instanceof AEssentiaKey;
        ItemStack container = heldContainer();
        int button = event.button();
        if (button == 0 && menu.getCarried().isEmpty() && container == null && essentia && entry.isCraftable()
                && (isViewOnlyCraftable() || entry.getStoredAmount() == 0)) {
            menu.handleInteraction(entry.getSerial(), InventoryAction.AUTO_CRAFT);
            return true;
        }
        if (!essentiaGesturesAtAll()) {
            if (essentia && container != null) {
                showGestureHint("needs_access_card");
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }
        if (button == 0 && hit instanceof RepoSlot) {
            if (essentia && container == null && menu.getCarried().isEmpty()) {
                var key = (AEssentiaKey) entry.getWhat();
                ClientPacketDistributor.sendToServer(new EssentiaPhialTakePayload(menu.containerId, key.getId()));
                return true;
            }
            if (container != null) {
                if (!essentia) {
                    if (!cursorIsContainer()) return super.mouseClicked(event, doubleClick);
                    showGestureHint("store_with_right_click");
                } else if (EssentiaFillHelper.isContainerEmpty(container)) {
                    var key = (AEssentiaKey) entry.getWhat();
                    ClientPacketDistributor.sendToServer(new EssentiaFillPayload(
                            menu.containerId, key.getId(), whereHeld(), container, event.hasShiftDown()));
                } else {
                    showGestureHint("empty_with_right_click");
                }
                return true;
            }
        }
        if (button == 1 && handleRightClick(hit, container, event.hasShiftDown())) {
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void showGestureHint(String key) {
        menu.getPlayerInventory().player.sendOverlayMessage(
                Component.translatable("thaumicenergistics_ce.gui.essentia." + key));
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

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == 1 && depositPressed) {
            depositPressed = false;
            return true;
        }
        return super.mouseReleased(event);
    }

    private boolean handleRightClick(Slot hit, ItemStack container, boolean shift) {
        if (shift && hit != null && menu.isPlayerSideSlot(hit)
                && EssentiaFillHelper.isSupportedContainer(hit.getItem())) {
            depositPressed = true;
            ClientPacketDistributor.sendToServer(new EssentiaDepositPayload(menu.containerId, menu.slots.indexOf(hit)));
            return true;
        }
        if (!(hit instanceof RepoSlot) || container == null) {
            return false;
        }
        if (EssentiaFillHelper.isContainerEmpty(container)) {
            return !TcRegistry.isPhial(container);
        }
        depositPressed = true;
        ClientPacketDistributor.sendToServer(new EssentiaDepositPayload(menu.containerId, whereHeld()));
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
