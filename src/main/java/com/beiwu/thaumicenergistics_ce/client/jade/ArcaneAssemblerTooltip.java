package com.beiwu.thaumicenergistics_ce.client.jade;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.JadeIds;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.Element;
import snownee.jade.api.ui.JadeUI;
import com.beiwu.thaumicenergistics_ce.integration.jade.ArcaneAssemblerProvider;
import com.beiwu.thaumicenergistics_ce.integration.jade.JadeGridState;
import com.beiwu.thaumicenergistics_ce.util.ThEItemTags;

public final class ArcaneAssemblerTooltip implements IBlockComponentProvider {

    public static final ArcaneAssemblerTooltip INSTANCE = new ArcaneAssemblerTooltip();

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        CompoundTag tag = accessor.getServerData();
        if (!tag.contains(JadeGridState.TAG)) {
            return;
        }
        tooltip.remove(JadeIds.UNIVERSAL_ITEM_STORAGE);
        tooltip.remove(JadeIds.UNIVERSAL_ITEM_STORAGE_DEFAULT);
        
        JadeGridState state = JadeGridState.read(tag);
        tooltip.add(JadeUI.text(state.label().copy().withStyle(state.colour())));

        String source = tag.getStringOr(ArcaneAssemblerProvider.TAG_VIS_SOURCE, "");
        if (source.matches("[0-9A-F]{4}")) {
            Component address = new appeng.util.helpers.P2PHelper()
                    .toColoredHexString((short) Integer.parseInt(source, 16));
            tooltip.add(JadeUI.text(Component.translatable(
                            "jade.thaumicenergistics_ce.arcane_assembler.vis_source", address)
                    .withStyle(ChatFormatting.GRAY)));
        }

        if (tag.getBooleanOr(ArcaneAssemblerProvider.TAG_CRAFTING, false)) {
            if (!tag.contains(ArcaneAssemblerProvider.TAG_WAIT)) {
                tooltip.add(JadeUI.text(
                    Component.translatable("jade.thaumicenergistics_ce.arcane_assembler.crafting")
                            .withStyle(ChatFormatting.WHITE)));
            }
            ListTag inputs = tag.getListOrEmpty(ArcaneAssemblerProvider.TAG_INPUTS);
            List<Element> row = new ArrayList<>();
            var level = accessor.getLevel();
            if (level != null) {
                var registries = level.registryAccess();
                for (int i = 0; i < inputs.size(); i++) {
                    ItemStack input = ThEItemTags.load(inputs.getCompoundOrEmpty(i), registries);
                    if (!input.isEmpty()) {
                        row.add(JadeUI.item(input));
                    }
                }
            }
            row.add(JadeUI.progressArrow(tag.getFloatOr(ArcaneAssemblerProvider.TAG_PROGRESS, 0.0F)));
            if (level != null) {
                ItemStack product = ThEItemTags.load(tag.getCompoundOrEmpty(ArcaneAssemblerProvider.TAG_TARGET_STACK),
                        level.registryAccess());
                if (!product.isEmpty()) {
                    row.add(JadeUI.item(product));
                }
            }
            if (row.size() > 1) {
                tooltip.add(row);
            }
            String target = tag.getStringOr(ArcaneAssemblerProvider.TAG_TARGET, "");
            if (!target.isEmpty()) {
                tooltip.add(JadeUI.text(
                        Component.translatable("jade.thaumicenergistics_ce.arcane_assembler.produces",
                                        Component.translatable(target))
                                .withStyle(ChatFormatting.GRAY)));
            }
        }

        tooltip.add(JadeUI.text(Component.translatable(
                        "jade.thaumicenergistics_ce.arcane_assembler.aura",
                        tag.getIntOr(ArcaneAssemblerProvider.TAG_AURA, 0),
                        tag.getIntOr(ArcaneAssemblerProvider.TAG_LIMIT, 0))
                .withStyle(ChatFormatting.GRAY)));

        int discount = tag.getIntOr(ArcaneAssemblerProvider.TAG_DISCOUNT, 0);
        if (discount > 0) {
            tooltip.add(JadeUI.text(Component.translatable(
                            "jade.thaumicenergistics_ce.arcane_assembler.discount",
                            Component.literal(discount + "%").withStyle(ChatFormatting.GOLD))
                    .withStyle(ChatFormatting.GRAY)));
        }

        int speed = tag.getIntOr(ArcaneAssemblerProvider.TAG_SPEED, 0);
        if (speed > 0) {
            tooltip.add(JadeUI.text(Component.translatable(
                            "jade.thaumicenergistics_ce.arcane_assembler.speed", speed)
                    .withStyle(ChatFormatting.GRAY)));
        }

        if (tag.getIntOr(ArcaneAssemblerProvider.TAG_PATTERNS, 0) > 0) {
            tooltip.add(JadeUI.text(Component.translatable(
                            "jade.thaumicenergistics_ce.arcane_assembler.patterns",
                            tag.getIntOr(ArcaneAssemblerProvider.TAG_PATTERNS, 0))
                    .withStyle(ChatFormatting.GRAY)));
        }

        ListTag outputs = tag.getListOrEmpty(ArcaneAssemblerProvider.TAG_OUTPUTS);
        if (!outputs.isEmpty()) {
            var level = accessor.getLevel();
            if (level != null) {
                var registries = level.registryAccess();
                List<Element> icons = new ArrayList<>();
                for (int i = 0; i < outputs.size(); i++) {
                    ItemStack output = ThEItemTags.load(outputs.getCompoundOrEmpty(i), registries);
                    if (output.isEmpty()) {
                        continue;
                    }
                    icons.add(JadeUI.item(output));
                    if (icons.size() == 9) {
                        tooltip.add(icons);
                        icons = new ArrayList<>();
                    }
                }
                if (!icons.isEmpty()) {
                    tooltip.add(icons);
                }
            }
        }

        Component wait = decode(tag, ArcaneAssemblerProvider.TAG_WAIT);
        if (wait != null) {
            tooltip.add(JadeUI.text(Component.translatable(
                            "jade.thaumicenergistics_ce.arcane_assembler.waiting", wait)
                    .withStyle(ChatFormatting.GOLD)));
        }
        Component refusal = decode(tag, ArcaneAssemblerProvider.TAG_REFUSAL);
        if (refusal != null) {
            tooltip.add(JadeUI.text(Component.translatable(
                            "jade.thaumicenergistics_ce.arcane_assembler.refused", refusal)
                    .withStyle(ChatFormatting.RED)));
        }
    }

    private static @Nullable Component decode(CompoundTag tag, String key) {
        Tag encoded = tag.get(key);
        if (encoded == null) {
            return null;
        }
        return ComponentSerialization.CODEC.parse(NbtOps.INSTANCE, encoded).result().orElse(null);
    }

    @Override
    public Identifier getUid() {
        return ArcaneAssemblerProvider.UID;
    }

    @Override
    public int getDefaultPriority() {
        return 1500;
    }
}
