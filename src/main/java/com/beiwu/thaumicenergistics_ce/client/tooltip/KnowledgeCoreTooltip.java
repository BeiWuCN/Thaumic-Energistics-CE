package com.beiwu.thaumicenergistics_ce.client.tooltip;

import com.mojang.datafixers.util.Either;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import com.beiwu.thaumicenergistics_ce.ThEIds;
import com.beiwu.thaumicenergistics_ce.inventory.HandlerKnowledgeCore;
import com.beiwu.thaumicenergistics_ce.recipe.arcane.ThEArcanePattern;
import com.beiwu.thaumicenergistics_ce.registry.TECEItems;

/**
 * 知识核心物品提示里的样板产物图标，按知识记录仪的 7 列排法摆成网格。
 * 文字行放不下图标，所以走自定义 tooltip 组件，不跟 {@code appendHoverText} 那批文字一起排。
 */
@EventBusSubscriber(modid = ThEIds.MODID, value = Dist.CLIENT)
public final class KnowledgeCoreTooltip {

    private KnowledgeCoreTooltip() {}

    @SubscribeEvent
    public static void appendPatterns(RenderTooltipEvent.GatherComponents event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty() || !stack.is(TECEItems.KNOWLEDGE_CORE.get())) {
            return;
        }
        var level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        HandlerKnowledgeCore core = HandlerKnowledgeCore.of(stack, level.registryAccess());
        if (core == null || core.patterns().isEmpty()) {
            return;
        }
        List<ItemStack> icons = new ArrayList<>(core.patterns().size());
        for (ThEArcanePattern pattern : core.patterns()) {
            icons.add(pattern.result().copy());
        }
        var elements = event.getTooltipElements();
        String capacityText = core.describeCapacity().getString();
        int insertAt = elements.size();
        for (int i = 0; i < elements.size(); i++) {
            if (elements.get(i).left().map(FormattedText::getString).orElse("").equals(capacityText)) {
                insertAt = i + 1;
                break;
            }
        }
        elements.add(insertAt, Either.right(new Rows(List.copyOf(icons))));
    }

    /** 7 列物品网格，每格 18px（16px 图标 + 2px 间隙）。 */
    public record Rows(List<ItemStack> icons) implements TooltipComponent, ClientTooltipComponent {

        private static final int COLUMNS = 7;
        private static final int CELL = 18;

        @Override
        public int getHeight(Font font) {
            return (icons.size() + COLUMNS - 1) / COLUMNS * CELL;
        }

        @Override
        public int getWidth(Font font) {
            return Math.min(icons.size(), COLUMNS) * CELL;
        }

        @Override
        public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
            for (int i = 0; i < icons.size(); i++) {
                graphics.item(icons.get(i), x + i % COLUMNS * CELL + 1, y + i / COLUMNS * CELL + 1);
            }
        }
    }
}
