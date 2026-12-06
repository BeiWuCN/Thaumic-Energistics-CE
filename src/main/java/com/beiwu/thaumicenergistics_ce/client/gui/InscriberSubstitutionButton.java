package com.beiwu.thaumicenergistics_ce.client.gui;

import appeng.client.gui.Icon;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

/** 铭刻机面板上的替换开关，画的是 AE2 自己那对图标：绿是开，红是关。 */
public class InscriberSubstitutionButton extends Button {

    private static final int SIZE = 8;

    private boolean on;

    private Component tooltipText = Component.empty();

    public InscriberSubstitutionButton(int x, int y, OnPress onPress) {
        super(x, y, SIZE, SIZE, Component.empty(), onPress, DEFAULT_NARRATION);
    }

    /** 状态每帧都由菜单重读，提示语只在它真的变了时才重建。 */
    public void update(boolean substitution, Component tooltip) {
        on = substitution;
        if (!tooltip.equals(tooltipText)) {
            tooltipText = tooltip;
            setTooltip(Tooltip.create(tooltip));
        }
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (isHovered()) {
            graphics.fill(getX(), getY(), getX() + SIZE, getY() + SIZE, 0x55FFFFFF);
        }
        Icon icon = on ? Icon.S_SUBSTITUTION_ENABLED : Icon.S_SUBSTITUTION_DISABLED;
        icon.getBlitter().dest(getX(), getY(), SIZE, SIZE).blit(graphics);
    }
}
