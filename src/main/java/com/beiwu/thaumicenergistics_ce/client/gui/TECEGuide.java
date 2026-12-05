package com.beiwu.thaumicenergistics_ce.client.gui;

import com.beiwu.thaumicenergistics_ce.ThEIds;
import guideme.GuidesCommon;
import guideme.PageAnchor;
import net.minecraft.world.entity.player.Player;

public final class TECEGuide {
    private TECEGuide() {}

    static PageAnchor page(String path) {
        return PageAnchor.page(ThEIds.id(path + ".md"));
    }

    public static String researchPage(String path) {
        if (path.startsWith("essentia_storage_")) {
            return "essentia-storage";
        }
        return switch (path) {
            case "base_energistics" -> "getting-started";
            case "digisentia", "essentia_level_emitter", "essentia_vibration_chamber" -> "essentia-buses";
            case "essentia_terminal", "wireless_essentia_terminal", "wireless_arcane_crafting_terminal",
                    "essentia_access_card" -> "terminals";
            case "essentia_cell_workbench" -> "essentia-storage";
            case "mystic_crystal_growth", "advanced_crystal_growth", "thaumic_crystal_tools",
                    "mystic_crystal_circuit", "mystic_processor" -> "thaumic-crystals";
            case "distillation_encoder" -> "distillation-patterns";
            case "arcane_terminal", "arcane_assembler", "knowledge_core", "knowledge_inscriber", "vis_interface",
                    "vis_connection_card" -> "arcane-crafting";
            case "alchemy_provider", "alchemy_provider_connection" -> "alchemy-automation";
            case "infusion_provider", "occult_monitor" -> "infusion-automation";
            case "golem_wifi_backpack", "flux_transfer_interface" -> "automation";
            default -> null;
        };
    }

    public static void open(Player player, String path) {
        GuidesCommon.openGuide(player, ThEIds.id("guide"), page(path));
    }
}
