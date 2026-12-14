package com.beiwu.thaumicenergistics_ce.client;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public final class OccultMonitorText {
    private OccultMonitorText() {}

    public static Component risk(boolean reporting, int tier) {
        if (!reporting) return idleRisk(tier);
        ChatFormatting riskColor = switch (tier) {
            case 1 -> ChatFormatting.DARK_BLUE;
            case 2 -> ChatFormatting.BLUE;
            case 3 -> ChatFormatting.DARK_PURPLE;
            case 4 -> ChatFormatting.YELLOW;
            case 5 -> ChatFormatting.GOLD;
            default -> ChatFormatting.DARK_RED;
        };
        return Component.translatable("thaumicenergistics_ce.monitor.bubble.risk",
                Component.translatable("gui.thaumaturge.infusion.instability." + (tier - 1)).withStyle(riskColor));
    }

    private static Component idleRisk(int tier) {
        int color = switch (tier) {
            case 1 -> 0x55FF55;
            case 2 -> 0xAAFF55;
            case 3 -> 0xFFFF55;
            case 4 -> 0xFFAA55;
            default -> 0xFF5555;
        };
        return Component.translatable("thaumicenergistics_ce.monitor.bubble.risk",
                Component.translatable("thaumicenergistics_ce.jade.monitor.risk." + tier))
                .withStyle(style -> style.withColor(color));
    }

    public static Component stability(int timesTen, int stabilityTier) {
        String stabilityKey = switch (stabilityTier) {
            case 1 -> "very_stable";
            case 2 -> "stable";
            case 3 -> "unstable";
            default -> "very_unstable";
        };
        ChatFormatting stabilityColor = switch (stabilityTier) {
            case 1 -> ChatFormatting.GREEN;
            case 2 -> ChatFormatting.YELLOW;
            case 3 -> ChatFormatting.GOLD;
            default -> ChatFormatting.RED;
        };
        Component stabilityValue = Component.literal(String.format("%.1f", timesTen / 10.0F))
                .append(" (")
                .append(Component.translatable("gui.thaumaturge.infusion.stability." + stabilityKey))
                .append(")")
                .withStyle(stabilityColor);
        return Component.translatable("thaumicenergistics_ce.monitor.bubble.instability", stabilityValue);
    }
}
