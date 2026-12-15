package com.beiwu.thaumicenergisticsce.client.gui;

import com.beiwu.thaumicenergisticsce.ThEIds;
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
            case "digisentia", "essentia_access_card" -> "essentia-buses";
            case "essentia_level_emitter" -> "level-emitter";
            case "essentia_vibration_chamber" -> "vibration-chamber";
            case "essentia_terminal" -> "terminals";
            case "wireless_essentia_terminal", "wireless_arcane_crafting_terminal" -> "wireless";
            case "essentia_cell_workbench" -> "cell-workbench";
            case "thaumic_crystal_growth", "advanced_crystal_growth", "thaumic_crystal_tools",
                    "thaumic_crystal_circuit", "thaumic_processor" -> "thaumic-crystals";
            case "distillation_encoder" -> "distillation-patterns";
            case "arcane_terminal" -> "arcane-crafting";
            case "arcane_assembler", "knowledge_core", "knowledge_inscriber" -> "assembly";
            case "vis_interface", "vis_connection_card" -> "vis-relay";
            case "alchemy_provider", "alchemy_provider_connection" -> "alchemy-automation";
            case "infusion_provider" -> "infusion-automation";
            case "occult_monitor" -> "monitor";
            case "golem_wifi_backpack" -> "golem-infusion";
            case "flux_transfer_interface" -> "flux-transfer";
            case "focus_aewrench" -> "wrench";
            case "gacha_box", "fluix_brain" -> "probability";
            default -> null;
        };
    }

    public static void open(Player player, String path) {
        GuidesCommon.openGuide(player, ThEIds.id("guide"), page(path));
    }
}
