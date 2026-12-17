package com.beiwu.thaumicenergisticsce.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.resources.Identifier;

final class MachineButtonStyle {
    private MachineButtonStyle() {}

    static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(
                    com.beiwu.thaumicenergisticsce.ThEIds.MODID, "textures/gui/button.png");

    static void renderLabel(GuiGraphicsExtractor graphics, Button button, int width, int offsetY) {
        String text = button.getMessage().getString();
        if (text.isEmpty()) {
            return;
        }
        var font = Minecraft.getInstance().font;
        graphics.text(
                font,
                text,
                button.getX() + (width - font.width(text)) / 2,
                button.getY() + offsetY,
                0xFF000000,
                false);
    }
}
