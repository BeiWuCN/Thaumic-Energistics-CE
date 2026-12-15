package com.beiwu.thaumicenergisticsce.client.gui;

import appeng.client.Point;
import appeng.client.gui.widgets.Scrollbar;
import com.leclowndu93150.thaumaturge.api.aspect.AspectComponents;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.client.AspectRendering;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import com.beiwu.thaumicenergisticsce.ThEIds;
import com.beiwu.thaumicenergisticsce.menu.MenuDistillationEncoder;
import com.beiwu.thaumicenergisticsce.menu.slot.AspectSelectSlot;
import com.beiwu.thaumicenergisticsce.network.EncoderActionPayload;

public class ScreenDistillationEncoder extends AbstractContainerScreen<MenuDistillationEncoder> {

    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(ThEIds.MODID, "textures/gui/distillation_encoder.png");

    private static final int WIDTH = 176;

    private static final int HEIGHT = 234;

    private static final int TITLE_X = 8;
    private static final int TITLE_Y = 6;
    private static final int INVENTORY_LABEL_X = 8;
    private static final int INVENTORY_LABEL_Y = HEIGHT - 94;

    private static final int ASPECT_SIZE = 16;

    private static final int BUTTON_X = 140;
    private static final int BUTTON_Y = 94;

    private static final int SCROLL_X = 82;
    private static final int SCROLL_Y = 24;
    private static final int SCROLL_HEIGHT = 108;

    private final Scrollbar aspectScrollbar = new Scrollbar(Scrollbar.SMALL);

    private EncodeButton encodeButton;

    public ScreenDistillationEncoder(
            MenuDistillationEncoder menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
        this.titleLabelX = TITLE_X;
        this.titleLabelY = TITLE_Y;
        this.inventoryLabelX = INVENTORY_LABEL_X;
        this.inventoryLabelY = INVENTORY_LABEL_Y;
    }

    @Override
    protected void init() {
        super.init();
        encodeButton = addRenderableWidget(new EncodeButton(
                leftPos + BUTTON_X,
                topPos + BUTTON_Y,
                Component.translatable("thaumicenergisticsce.gui.encode"),
                button -> menu.sendAction(EncoderActionPayload.ACTION_ENCODE, 0)));
        aspectScrollbar.setPosition(new Point(leftPos + SCROLL_X, topPos + SCROLL_Y));
        aspectScrollbar.setHeight(SCROLL_HEIGHT);
    }

    @Override
    public void containerTick() {
        super.containerTick();
        aspectScrollbar.tick();
        if (encodeButton != null) {
            encodeButton.active = menu.canEncode();
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        menu.ensureAspects();
        syncScrollbar();
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        renderAspectTooltip(graphics, mouseX, mouseY);
    }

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
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blit(
                RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0.0F, 0.0F, WIDTH, HEIGHT, 256, 256);
        if (aspectScrollbar.isVisible()) {
            aspectScrollbar.drawForegroundLayer(
                    graphics, new Rect2i(leftPos, topPos, WIDTH, HEIGHT), Point.ZERO);
        }

        if (menu.sourceRevealsNothing()) {
            graphics.centeredText(
                    font,
                    Component.translatable("thaumicenergisticsce.gui.distillation_encoder.not_scanned"),
                    leftPos + 73,
                    topPos + 78,
                    0xFFAAAAAA);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractLabels(graphics, mouseX, mouseY);

        List<Holder<IAspect>> aspects = menu.aspects();
        for (Slot slot : menu.slots) {
            if (slot instanceof AspectSelectSlot aspectSlot && aspectSlot.aspectIndex() < 0) {
                Holder<IAspect> picked = menu.pickedAspect();
                if (picked != null) {
                    AspectRendering.renderGui(graphics, font, slot.x, slot.y, picked, 0.0F);
                }
                continue;
            }
            if (slot instanceof AspectSelectSlot aspectSlot && aspectSlot.isFilled()) {
                int index = aspectSlot.aspectIndex() + menu.aspectScroll();
                if (index < 0 || index >= aspects.size() || !menu.isAspectRevealed(index)) {
                    continue;
                }
                int x = slot.x;
                int y = slot.y;
                AspectRendering.renderGui(graphics, font, x, y, aspects.get(index), menu.aspectAmountFor(index));

                if (menu.localSelection() == index) {
                    graphics.outline(x - 1, y - 1, ASPECT_SIZE + 2, ASPECT_SIZE + 2, 0xFFFFD700);
                }
            }
        }
    }

    private void renderAspectTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (hoveredSlot instanceof AspectSelectSlot aspectSlot) {
            if (aspectSlot.aspectIndex() < 0) {
                return;
            }
            int index = aspectSlot.aspectIndex() + menu.aspectScroll();
            List<Holder<IAspect>> aspects = menu.aspects();
            if (index >= 0 && index < aspects.size() && menu.isAspectRevealed(index)) {
                var name = AspectComponents.trueName(aspects.get(index));
                graphics.setTooltipForNextFrame(font, name, mouseX, mouseY);
            }
            return;
        }
    }

    private void syncScrollbar() {
        int maxScroll = Math.max(0, menu.aspectCount() - MenuDistillationEncoder.ASPECT_SLOTS);
        aspectScrollbar.setVisible(maxScroll > 0);
        if (maxScroll > 0) {
            aspectScrollbar.setRange(0, maxScroll, 1);
            aspectScrollbar.setCurrentScroll(menu.aspectScroll());
        } else if (menu.aspectScroll() != 0) {
            menu.setAspectScroll(0);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (aspectScrollbar.isVisible()
                && aspectScrollbar.onMouseWheel(new Point((int) mouseX, (int) mouseY), scrollY)) {
            menu.setAspectScroll(aspectScrollbar.getCurrentScroll());
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (aspectScrollbar.isVisible()
                && aspectScrollbar.getBounds().contains((int) event.x(), (int) event.y())
                && aspectScrollbar.onMouseDown(new Point((int) event.x(), (int) event.y()), event.button())) {
            menu.setAspectScroll(aspectScrollbar.getCurrentScroll());
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (aspectScrollbar.isVisible()
                && aspectScrollbar.onMouseDrag(new Point((int) event.x(), (int) event.y()), event.button())) {
            menu.setAspectScroll(aspectScrollbar.getCurrentScroll());
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        aspectScrollbar.onMouseUp(new Point((int) event.x(), (int) event.y()), event.button());
        return super.mouseReleased(event);
    }

}
