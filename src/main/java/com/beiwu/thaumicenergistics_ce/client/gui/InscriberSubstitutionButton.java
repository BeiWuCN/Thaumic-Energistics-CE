package com.beiwu.thaumicenergistics_ce.client.gui;

import appeng.client.gui.style.Blitter;
import appeng.util.Icon;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

/** 知识记录仪的替换开关，位置和图标沿用 AE2 样板终端的那个。 */
public class InscriberSubstitutionButton extends Button {

    private static final int SIZE = 8;

    private Icon icon = Icon.S_SUBSTITUTION_ENABLED;

    private Component tooltipText = Component.empty();

    public InscriberSubstitutionButton(int x, int y, Component tooltip, OnPress onPress) {
        super(x, y, SIZE, SIZE, Component.empty(), onPress, DEFAULT_NARRATION);
        update(true, tooltip);
    }

    public void update(boolean substitution, Component tooltip) {
        icon = substitution ? Icon.S_SUBSTITUTION_ENABLED : Icon.S_SUBSTITUTION_DISABLED;
        if (!tooltip.equals(tooltipText)) {
            tooltipText = tooltip;
            setTooltip(Tooltip.create(tooltip));
        }
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // AE2 自己的这个按钮也没有悬停高亮，配上提示框就够了；画在这里会被 8x8 的图标整个盖住。
        Blitter.icon(icon).dest(getX(), getY(), SIZE, SIZE).blit(graphics);
    }
}
