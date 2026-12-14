package com.beiwu.thaumicenergistics_ce.client.jade;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.JadeUI;
import com.beiwu.thaumicenergistics_ce.client.OccultMonitorText;
import com.beiwu.thaumicenergistics_ce.integration.jade.OccultMonitorProvider;
import com.beiwu.thaumicenergistics_ce.integration.jade.JadeGridState;

public final class OccultMonitorTooltip implements IBlockComponentProvider {

    public static final OccultMonitorTooltip INSTANCE = new OccultMonitorTooltip();

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        CompoundTag tag = accessor.getServerData();
        if (!tag.contains(JadeGridState.TAG)) {
            return;
        }
        JadeGridState state = JadeGridState.read(tag);
        tooltip.add(JadeUI.text(state.label().copy().withStyle(state.colour())));

        if (!tag.getBooleanOr(OccultMonitorProvider.TAG_HAS_BOOK, false)) {
            tooltip.add(JadeUI.text(Component.translatable("thaumicenergistics_ce.jade.monitor.no_book")
                    .withStyle(ChatFormatting.GOLD)));
        }
        boolean reporting = tag.getBooleanOr(OccultMonitorProvider.TAG_REPORTING, false);
        int stabilityTier = tag.getIntOr(OccultMonitorProvider.TAG_STABILITY_TIER, 0);
        if (stabilityTier > 0) {
            tooltip.add(JadeUI.text(OccultMonitorText.risk(reporting, tag.getIntOr(OccultMonitorProvider.TAG_TIER, 0))));
            tooltip.add(JadeUI.text(OccultMonitorText.stability(tag.getIntOr(OccultMonitorProvider.TAG_STABILITY, 0), stabilityTier)));
        }
        if (!reporting) return;

        if (accessor.getPlayer().isShiftKeyDown()) {
            tooltip.add(JadeUI.text(Component.translatable(
                        "thaumicenergistics_ce.jade.monitor.instability",
                        tag.getIntOr(OccultMonitorProvider.TAG_BASE, 0)
                                + tag.getIntOr(OccultMonitorProvider.TAG_ALTAR, 0),
                        tag.getIntOr(OccultMonitorProvider.TAG_BASE, 0),
                        tag.getIntOr(OccultMonitorProvider.TAG_ALTAR, 0))
                    .withStyle(ChatFormatting.GRAY)));

        }

        if (tag.getBooleanOr(OccultMonitorProvider.TAG_CRAFTING, false)) {
            tooltip.add(JadeUI.text(
                    Component.translatable("thaumicenergistics_ce.jade.monitor.crafting")
                            .withStyle(ChatFormatting.WHITE)));
        }

        ListTag wanted = tag.getListOrEmpty(OccultMonitorProvider.TAG_WANTED);
        if (!wanted.isEmpty()) {
            List<Component> names = new ArrayList<>();
            for (int i = 0; i < wanted.size(); i++) {
                names.add(Component.translatable("aspect.thaumaturge." + wanted.getStringOr(i, "")));
            }
            tooltip.add(JadeUI.text(Component.translatable(
                            "thaumicenergistics_ce.jade.monitor.shortages", join(names))
                    .withStyle(ChatFormatting.YELLOW)));
        } else if (tag.getBooleanOr(OccultMonitorProvider.TAG_CRAFTING, false)) {
            tooltip.add(JadeUI.text(Component.translatable("thaumicenergistics_ce.jade.monitor.essence_ok")
                    .withStyle(ChatFormatting.GREEN)));
        }
    }

    private static Component join(List<Component> parts) {
        MutableComponent joined = Component.empty();
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) {
                joined.append(Component.literal(", "));
            }
            joined.append(parts.get(i));
        }
        return joined;
    }

    @Override
    public Identifier getUid() {
        return OccultMonitorProvider.UID;
    }
}
