package com.beiwu.thaumicenergisticsce.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.resources.ResourceLocation;

final class MachineButtonStyle {
    private MachineButtonStyle() {}

    static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(
                    com.beiwu.thaumicenergisticsce.ThEIds.MODID, "textures/gui/button.png");

    static void renderLabel(GuiGraphics graphics, Button button, int width, int offsetY) {
        String text = button.getMessage().getString();
        if (text.isEmpty()) {
            return;
        }
        var font = Minecraft.getInstance().font;
        graphics.drawString(
                font,
                text,
                button.getX() + (width - font.width(text)) / 2,
                button.getY() + offsetY,
                0x000000,
                false);
    }
}
