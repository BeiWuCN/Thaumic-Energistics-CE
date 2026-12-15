package com.beiwu.thaumicenergisticsce.client.gui;

import appeng.client.Point;
import appeng.client.gui.widgets.Scrollbar;
import com.leclowndu93150.thaumaturge.api.aspect.AspectComponents;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.client.AspectRendering;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import com.beiwu.thaumicenergisticsce.ThEIds;
import com.beiwu.thaumicenergisticsce.menu.MenuDistillationEncoder;
import com.beiwu.thaumicenergisticsce.menu.slot.AspectSelectSlot;
import com.beiwu.thaumicenergisticsce.network.EncoderActionPayload;

/**
 * 蒸馏编码台的界面：整体 blit 本 mod 自己的美术图，槽位由菜单放在美术图画的坐标上。
 * 不走 AE2 的界面样式系统：它只解析 AE2 命名空间里的样式文档，附加模组的贴图引用不到。
 */
public class ScreenDistillationEncoder extends AbstractContainerScreen<MenuDistillationEncoder> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(ThEIds.MODID, "textures/gui/distillation_encoder.png");

    private static final int WIDTH = 176;

    /** 234 行不是 229：美术图的不透明像素占 y=0..233，最后五行是底部斜面。 */
    private static final int HEIGHT = 234;

    private static final int TITLE_X = 8;
    private static final int TITLE_Y = 6;
    private static final int INVENTORY_LABEL_X = 8;
    private static final int INVENTORY_LABEL_Y = HEIGHT - 94;

    /** 要素在格里的绘制大小，和 Thaumaturge 自己的 GUI 要素尺寸一致。 */
    private static final int ASPECT_SIZE = 16;

    /** Encode 按钮左上角，单位是面板像素：格子之间那条 34x14 的裸面板。 */
    private static final int BUTTON_X = 140;
    private static final int BUTTON_Y = 94;

    private static final int SCROLL_X = 82;
    private static final int SCROLL_Y = 24;
    private static final int SCROLL_HEIGHT = 108;

    private final Scrollbar aspectScrollbar = new Scrollbar(Scrollbar.SMALL);

    private EncodeButton encodeButton;

    public ScreenDistillationEncoder(
            MenuDistillationEncoder menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = WIDTH;
        this.imageHeight = HEIGHT;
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
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // 这一行来自源物品，客户端菜单从不知道它什么时候到。
        menu.ensureAspects();
        syncScrollbar();
        renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderAspectTooltip(graphics, mouseX, mouseY);
        renderTooltip(graphics, mouseX, mouseY);
    }

    /**
     * 悬停框换成 AE2 的配色，见 {@link Ae2SlotHighlight}。
     * 不调 super：基类那版先贴一层半透明白方块，框底会发白。
     */
    @Override
    protected void renderSlotHighlight(GuiGraphics graphics, Slot slot, int mouseX, int mouseY, float partialTick) {
        Ae2SlotHighlight.render(graphics, slot);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, WIDTH, HEIGHT);
        if (aspectScrollbar.isVisible()) {
            aspectScrollbar.drawForegroundLayer(
                    graphics, new Rect2i(leftPos, topPos, imageWidth, imageHeight), Point.ZERO);
        }

        // 要素全未发现的物品行是空的，也没有解释，界面看着像坏了。
        // 这里把该行清空，不画淡，免得盖住这条提示。
        if (menu.sourceRevealsNothing()) {
            graphics.drawCenteredString(
                    font,
                    Component.translatable("thaumicenergisticsce.gui.distillation_encoder.not_scanned"),
                    leftPos + 73,
                    topPos + 78,
                    0xFFAAAAAA);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);

        List<Holder<IAspect>> aspects = menu.aspects();
        for (Slot slot : menu.slots) {
            if (slot instanceof AspectSelectSlot aspectSlot && aspectSlot.aspectIndex() < 0) {
                // 选中的格：槽位里什么都不放，这里存的是选择，不是物品堆。
                Holder<IAspect> picked = menu.pickedAspect();
                if (picked != null) {
                    // 故意不写数量：这一格就是选择，数量由源格显示。
                    AspectRendering.renderGui(graphics, font, slot.x, slot.y, picked, 0.0F);
                }
                continue;
            }
            if (slot instanceof AspectSelectSlot aspectSlot && aspectSlot.isFilled()) {
                int index = aspectSlot.aspectIndex() + menu.aspectScroll();
                // 未发现的要素在行里占位但不画：画出图标就等于宣称玩家已经知道它。
                if (index < 0 || index >= aspects.size() || !menu.isAspectRevealed(index)) {
                    continue;
                }
                // 用槽位坐标，不用屏幕坐标：[renderLabels] 已在面板偏移的位姿里跑，
                // 再加一次 [leftPos] 会让每个图标的距离翻倍。
                int x = slot.x;
                int y = slot.y;
                // 数量交给渲染器画在格的角上：样板的产出数量。
                AspectRendering.renderGui(graphics, font, x, y, aspects.get(index), menu.aspectAmountFor(index));

                if (menu.localSelection() == index) {
                    // 选中的格外加一圈边框，向内缩一格压在边界上；是画的，不用美术图。
                    graphics.renderOutline(x - 1, y - 1, ASPECT_SIZE + 2, ASPECT_SIZE + 2, 0xFFFFD700);
                }
            }
        }
    }

    private void renderAspectTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (hoveredSlot instanceof AspectSelectSlot aspectSlot) {
            if (aspectSlot.aspectIndex() < 0) {
                return;
            }
            int index = aspectSlot.aspectIndex() + menu.aspectScroll();
            List<Holder<IAspect>> aspects = menu.aspects();
            if (index >= 0 && index < aspects.size() && menu.isAspectRevealed(index)) {
                var name = AspectComponents.trueName(aspects.get(index));
                graphics.renderTooltip(font, name, mouseX, mouseY);
            }
            return;
        }
        // 两个样板槽是普通物品槽，tooltip 走原版。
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
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (aspectScrollbar.isVisible()
                && aspectScrollbar.getBounds().contains((int) mouseX, (int) mouseY)
                && aspectScrollbar.onMouseDown(new Point((int) mouseX, (int) mouseY), button)) {
            menu.setAspectScroll(aspectScrollbar.getCurrentScroll());
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (aspectScrollbar.isVisible()
                && aspectScrollbar.onMouseDrag(new Point((int) mouseX, (int) mouseY), button)) {
            menu.setAspectScroll(aspectScrollbar.getCurrentScroll());
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        aspectScrollbar.onMouseUp(new Point((int) mouseX, (int) mouseY), button);
        return super.mouseReleased(mouseX, mouseY, button);
    }

}
