package com.beiwu.thaumicenergistics_ce.client.render.bubble;

import com.beiwu.thaumicenergistics_ce.compat.thaumaturge.InfusionPreparation.IngredientIcon;
import com.beiwu.thaumicenergistics_ce.config.ThEConfig;
import com.beiwu.thaumicenergistics_ce.client.OccultMonitorText;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.core.Holder;
import org.jspecify.annotations.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import com.beiwu.thaumicenergistics_ce.blockentity.occultmonitor.BlockEntityOccultMonitor;

final class BubbleCells {

    private static final int LINE_HEIGHT = 11;

    static final int CHIP = 12;
    private static final int RECIPE_ICON = 16;
    private static final int CELL_GAP = 5;

    private static final int CHIP_ROW_HEIGHT = CHIP + 2;

    sealed interface Cell {}

    record TextCell(Component text) implements Cell {}

    record ItemCell(net.minecraft.client.renderer.item.ItemStackRenderState icon, int size) implements Cell {}

    record ChipCell(@Nullable Holder<IAspect> aspect) implements Cell {}

    private record Built(boolean reporting, int tier, int stabilityTier, String stability, boolean crafting, ItemStack craft, IngredientIcon center,
            List<BlockEntityOccultMonitor.EssentiaLine> essentia, List<Component> preparation, List<IngredientIcon> ingredients, int columns, List<List<Cell>> rows) {}

    private final Map<BlockEntityOccultMonitor, Built> built = new WeakHashMap<>();

    List<List<Cell>> rowsFor(Font font, BlockEntityOccultMonitor monitor) {
        if (!monitor.bubbleReporting() && monitor.bubbleStabilityTier() == 0) return List.of();
        List<BlockEntityOccultMonitor.EssentiaLine> essentia = monitor.bubbleEssentia();
        ItemStack craft = monitor.bubbleCraft();
        int columns = ThEConfig.MONITOR_INGREDIENTS_PER_ROW.get();
        Built previous = built.get(monitor);
        if (previous != null
                && previous.reporting() == monitor.bubbleReporting()
                && previous.tier() == monitor.bubbleTier()
                && previous.stabilityTier() == monitor.bubbleStabilityTier()
                && previous.stability().equals(monitor.bubbleStability())
                && previous.crafting() == monitor.bubbleCrafting()
                && ItemStack.matches(previous.craft(), craft)
                && previous.center().equals(monitor.bubbleCenter())
                && previous.essentia().equals(essentia)
                && previous.preparation().equals(monitor.bubblePreparation())
                && previous.ingredients().equals(monitor.bubbleIngredients()) && previous.columns() == columns) {
            return previous.rows();
        }
        List<List<Cell>> rows = rows(font, monitor, essentia, craft, columns);
        built.put(monitor, new Built(monitor.bubbleReporting(), monitor.bubbleTier(), monitor.bubbleStabilityTier(), monitor.bubbleStability(),
                monitor.bubbleCrafting(), craft, monitor.bubbleCenter(), essentia, monitor.bubblePreparation(), monitor.bubbleIngredients(), columns, rows));
        return rows;
    }

    private static List<List<Cell>> rows(Font font, BlockEntityOccultMonitor monitor,
            List<BlockEntityOccultMonitor.EssentiaLine> essentia, ItemStack craft, int columns) {
        if (!monitor.bubbleReporting()) {
            return List.of(List.of(new TextCell(OccultMonitorText.risk(false, monitor.bubbleTier()))), List.of(stabilityCell(monitor)));
        }
        List<List<Cell>> rows = new ArrayList<>();
        if (!craft.isEmpty()) {
            IngredientIcon center = monitor.bubbleCenter();
            List<Cell> recipeRow = new ArrayList<>();
            if (!center.stack().isEmpty()) {
                recipeRow.add(itemCell(center.stack(), monitor, RECIPE_ICON));
                recipeRow.add(new TextCell(Component.literal("→")
                        .withStyle(center.ready() ? ChatFormatting.WHITE : ChatFormatting.RED)));
            }
            recipeRow.add(itemCell(craft, monitor, RECIPE_ICON));
            Component name = craft.getHoverName();
            if (monitor.bubbleCrafting()) {
                name = Component.translatable("thaumicenergistics_ce.monitor.bubble.crafting", name);
            }
            recipeRow.add(new TextCell(name));
            rows.add(List.copyOf(recipeRow));
            rows.add(List.of());
        }
        rows.add(List.of(new TextCell(OccultMonitorText.risk(true, monitor.bubbleTier()))));
        rows.add(List.of(stabilityCell(monitor)));

        for (Component line : monitor.bubblePreparation()) {
            rows.add(List.of(new TextCell(line)));
        }
        if (!monitor.bubbleIngredients().isEmpty()) {
            rows.add(List.of());
            rows.add(List.of(new TextCell(Component.translatable(monitor.bubbleCrafting() ? "thaumicenergistics_ce.monitor.bubble.missing_pedestals"
                    : "thaumicenergistics_ce.monitor.bubble.pedestals"))));
            List<Cell> ingredientRow = new ArrayList<>();
            record PedestalCount(int ready, int total) {}
            var counts = new java.util.LinkedHashMap<appeng.api.stacks.AEItemKey, PedestalCount>();
            for (IngredientIcon ingredient : monitor.bubbleIngredients()) {
                var key = appeng.api.stacks.AEItemKey.of(ingredient.stack());
                if (key != null) {
                    var count = counts.getOrDefault(key, new PedestalCount(0, 0));
                    counts.put(key, new PedestalCount(count.ready() + (ingredient.ready() ? 1 : 0), count.total() + 1));
                }
            }
            for (var entry : counts.entrySet()) {
                var count = entry.getValue();
                if (monitor.bubbleCrafting() && count.ready() == count.total()) continue;
                ingredientRow.add(itemCell(entry.getKey().toStack(), monitor, CHIP));
                ingredientRow.add(new TextCell(Component.literal(count.ready() + "/" + count.total())
                        .withStyle(count.ready() == count.total() ? ChatFormatting.GRAY : ChatFormatting.RED)));
                if (ingredientRow.size() == columns * 2) {
                    rows.add(List.copyOf(ingredientRow));
                    ingredientRow.clear();
                }
            }
            if (!ingredientRow.isEmpty()) rows.add(List.copyOf(ingredientRow));
        }

        if (!essentia.isEmpty()) {
            rows.add(List.of());
            rows.add(List.of(new TextCell(Component.translatable("ae2.keytype.thaumicenergistics_ce.essentia"))));
        }
        List<Cell> aspectRow = new ArrayList<>();
        for (BlockEntityOccultMonitor.EssentiaLine line : essentia) {
            Holder<IAspect> aspect = aspectOf(line.aspect());
            boolean complete = line.drawn() >= line.total();
            aspectRow.add(new ChipCell(aspect));
            ChatFormatting color = complete ? ChatFormatting.GREEN
                    : monitor.bubbleCrafting() ? ChatFormatting.WHITE : ChatFormatting.RED;
            var quantity = Component.empty().append(Component.literal(line.drawn() + " / " + line.total())
                    .withStyle(color));
            if (line.missing() > 0) {
                quantity.append(" ").append(Component.translatable(
                        "thaumicenergistics_ce.monitor.bubble.essentia_shortfall", line.missing())
                        .withStyle(ChatFormatting.RED));
            }
            aspectRow.add(new TextCell(quantity));
            if (aspectRow.size() == 6) {
                rows.add(List.copyOf(aspectRow));
                aspectRow.clear();
            }
        }
        if (!aspectRow.isEmpty()) rows.add(List.copyOf(aspectRow));
        return rows;
    }

    private static ItemCell itemCell(ItemStack stack, BlockEntityOccultMonitor monitor, int size) {
        var icon = new net.minecraft.client.renderer.item.ItemStackRenderState();
        if (!stack.isEmpty()) {
            Minecraft.getInstance().getItemModelResolver().updateForTopItem(icon, stack,
                    net.minecraft.world.item.ItemDisplayContext.GUI, monitor.getLevel(), null, 0);
        }
        return new ItemCell(icon, size);
    }

    private static TextCell stabilityCell(BlockEntityOccultMonitor monitor) {
        return new TextCell(OccultMonitorText.stability(monitor.bubbleStabilityTimesTen(), monitor.bubbleStabilityTier()));
    }

    private static Holder<IAspect> aspectOf(String id) {
        Minecraft minecraft = Minecraft.getInstance();
        Identifier location = Identifier.tryParse(id);
        if (location == null || minecraft.level == null) {
            return null;
        }
        return Aspects.resolve(
                minecraft.level.registryAccess(),
                ResourceKey.create(IAspect.REGISTRY_KEY, location));
    }


    static float stride(Font font, Cell cell) {
        return cellWidth(font, cell) + CELL_GAP;
    }

    static float rowWidth(Font font, List<Cell> row) {
        float width = 0;
        for (int i = 0; i < row.size(); i++) {
            width += cellWidth(font, row.get(i));
            if (i < row.size() - 1) {
                width += CELL_GAP;
            }
        }
        return width;
    }

    static float rowHeight(List<Cell> row) {
        if (row.isEmpty()) return 4;
        return switch (row.getFirst()) {
            case ItemCell item -> item.size() + 2;
            case ChipCell ignored -> CHIP_ROW_HEIGHT;
            case TextCell ignored -> LINE_HEIGHT;
        };
    }

    private static float cellWidth(Font font, Cell cell) {
        return switch (cell) {
            case TextCell text -> font.width(text.text());
            case ChipCell ignored -> CHIP;
            case ItemCell item -> item.size();
        };
    }
}
