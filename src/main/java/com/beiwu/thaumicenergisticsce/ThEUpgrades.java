package com.beiwu.thaumicenergisticsce;

import appeng.api.upgrades.Upgrades;
import appeng.core.definitions.AEItems;
import appeng.core.definitions.AEParts;
import com.beiwu.thaumicenergisticsce.registry.TECEItems;
import java.util.List;

final class ThEUpgrades {
    private ThEUpgrades() {}

    static void registerUpgrades() {
        com.beiwu.thaumicenergisticsce.integration.megacells.MegaEssentiaCells.registerUpgrades();
        for (var cell : List.of(
                TECEItems.ESSENTIA_CELL_1K.get(),
                TECEItems.ESSENTIA_CELL_4K.get(),
                TECEItems.ESSENTIA_CELL_16K.get(),
                TECEItems.ESSENTIA_CELL_64K.get(),
                TECEItems.ESSENTIA_CELL_256K.get(),
                TECEItems.ESSENTIA_CELL_CREATIVE.get())) {
            Upgrades.add(AEItems.INVERTER_CARD, cell, 1, CELL_UPGRADE_NAME);
            Upgrades.add(AEItems.EQUAL_DISTRIBUTION_CARD, cell, 1, CELL_UPGRADE_NAME);
            Upgrades.add(AEItems.VOID_CARD, cell, 1, CELL_UPGRADE_NAME);
        }
        Upgrades.add(
                AEItems.SPEED_CARD,
                TECEItems.ARCANE_ASSEMBLER.get(),
                com.beiwu.thaumicenergisticsce.blockentity.assembler.AssemblerUpgrades.MAX_SPEED_UPGRADES);
        Upgrades.add(TECEItems.ESSENTIA_ACCESS_CARD.get(), AEParts.IMPORT_BUS, 1);
        Upgrades.add(TECEItems.ESSENTIA_ACCESS_CARD.get(), AEParts.EXPORT_BUS, 1);
        Upgrades.add(TECEItems.ESSENTIA_ACCESS_CARD.get(), AEParts.STORAGE_BUS, 1);
        com.beiwu.thaumicenergisticsce.integration.ae2.bus.EssentiaBusAccess.registerAddonUpgrades();
        Upgrades.add(TECEItems.ESSENTIA_ACCESS_CARD.get(), AEParts.INTERFACE, 1);
        Upgrades.add(TECEItems.ESSENTIA_ACCESS_CARD.get(), appeng.core.definitions.AEBlocks.INTERFACE, 1);
        Upgrades.add(TECEItems.ESSENTIA_ACCESS_CARD.get(), appeng.core.definitions.AEBlocks.PATTERN_PROVIDER, 1);
        Upgrades.add(TECEItems.ESSENTIA_ACCESS_CARD.get(), AEParts.PATTERN_PROVIDER, 1);
        Upgrades.add(TECEItems.ESSENTIA_ACCESS_CARD.get(), TECEItems.ARCANE_CRAFTING_TERMINAL.get(),
                1, ARCANE_TERMINAL_PART_UPGRADE_NAME);
        Upgrades.add(TECEItems.ESSENTIA_ACCESS_CARD.get(), TECEItems.WIRELESS_ARCANE_CRAFTING_TERMINAL.get(),
                1, ARCANE_TERMINAL_UPGRADE_NAME);
        Upgrades.add(
                TECEItems.VIS_CONNECTION_CARD.get(),
                TECEItems.WIRELESS_ARCANE_CRAFTING_TERMINAL.get(),
                1,
                ARCANE_TERMINAL_UPGRADE_NAME);
        Upgrades.add(
                TECEItems.VIS_CONNECTION_CARD.get(),
                TECEItems.ARCANE_CRAFTING_TERMINAL.get(),
                1,
                ARCANE_TERMINAL_PART_UPGRADE_NAME);
        Upgrades.add(TECEItems.VIS_CONNECTION_CARD.get(), TECEItems.ARCANE_ASSEMBLER.get(), 1,
                "block.thaumicenergisticsce.arcane_assembler");
    }

    private static final String CELL_UPGRADE_NAME = "item.thaumicenergisticsce.essentia_cell";

    private static final String ARCANE_TERMINAL_UPGRADE_NAME =
            "item.thaumicenergisticsce.wireless_arcane_crafting_terminal";

    private static final String ARCANE_TERMINAL_PART_UPGRADE_NAME =
            "item.thaumicenergisticsce.arcane_crafting_terminal";
}
