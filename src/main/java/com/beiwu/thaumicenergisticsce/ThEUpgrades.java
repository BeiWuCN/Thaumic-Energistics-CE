package com.beiwu.thaumicenergisticsce;

import appeng.api.upgrades.Upgrades;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.core.definitions.AEParts;
import com.beiwu.thaumicenergisticsce.registry.TECEItems;
import java.util.List;

final class ThEUpgrades {
    private ThEUpgrades() {}

    /**
     * 告诉 [AE2] 本 mod 的机器和存储元件收哪些升级卡。不注册，槽位会显示 [AE2] 的 "available upgrades" 表头，
     * 下面空着，那张表来自 [AE2] 自己的注册表。
     */
    static void registerUpgrades() {
        com.beiwu.thaumicenergisticsce.integration.megacells.MegaEssentiaCells.registerUpgrades();
        // [AE2] 的 [BasicCellInventory] 三种卡都读；源质要素不带 NBT，没有模糊卡。
        // 名称键是 [AE2] 自己的第四个参数，把五个等级并成一行 [tooltip]。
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
        // 每个 [ME 接口] 一张访问卡，方块形态和线缆部件都要。少了这两条，
        // [AE2] 的升级槽拒收我们的卡。同一个名称键让方块和部件共用一行。
        com.beiwu.thaumicenergisticsce.integration.ae2.bus.EssentiaBusAccess.registerAddonUpgrades();
        Upgrades.add(TECEItems.ESSENTIA_ACCESS_CARD.get(), AEBlocks.INTERFACE, 1, INTERFACE_UPGRADE_NAME);
        Upgrades.add(TECEItems.ESSENTIA_ACCESS_CARD.get(), AEParts.INTERFACE, 1, INTERFACE_UPGRADE_NAME);
        Upgrades.add(TECEItems.ESSENTIA_ACCESS_CARD.get(), AEParts.IMPORT_BUS, 1);
        Upgrades.add(TECEItems.ESSENTIA_ACCESS_CARD.get(), AEParts.EXPORT_BUS, 1);
        Upgrades.add(TECEItems.ESSENTIA_ACCESS_CARD.get(), AEParts.STORAGE_BUS, 1);
        Upgrades.add(TECEItems.ESSENTIA_ACCESS_CARD.get(), AEBlocks.PATTERN_PROVIDER, 1);
        Upgrades.add(TECEItems.ESSENTIA_ACCESS_CARD.get(), AEParts.PATTERN_PROVIDER, 1);
        Upgrades.add(TECEItems.ESSENTIA_ACCESS_CARD.get(), TECEItems.ARCANE_CRAFTING_TERMINAL.get(), 1);
        // 发信器只收合成卡：模糊卡按损伤与 NBT 匹配，源质两者都没有，登记了也只会骗人。
        Upgrades.add(AEItems.CRAFTING_CARD, TECEItems.ESSENTIA_LEVEL_EMITTER.get(), 1);
        // 同一张卡也进无线奥术终端自己的两个槽。少了这一行，[AE2] 槽位过滤器拒收，未注册的组合报告说放不下。
        Upgrades.add(
                TECEItems.ESSENTIA_ACCESS_CARD.get(),
                TECEItems.WIRELESS_ARCANE_CRAFTING_TERMINAL.get(),
                1,
                ARCANE_TERMINAL_UPGRADE_NAME);
        // vis 连接卡进同样两个槽。少了它自己那一行，[AE2] 槽位过滤器拒收；
        // 有它，合成从灵气取无类型 vis，不动网络能量。
        Upgrades.add(
                TECEItems.VIS_CONNECTION_CARD.get(),
                TECEItems.WIRELESS_ARCANE_CRAFTING_TERMINAL.get(),
                1,
                ARCANE_TERMINAL_UPGRADE_NAME);
        // 同一张卡也进装在电缆上的终端，它只有一个升级槽。
        // 卡放进去后，合成取电缆周围灵气的 vis，不动网络能量。
        Upgrades.add(
                TECEItems.VIS_CONNECTION_CARD.get(),
                TECEItems.ARCANE_CRAFTING_TERMINAL.get(),
                1,
                ARCANE_TERMINAL_PART_UPGRADE_NAME);
        Upgrades.add(TECEItems.VIS_CONNECTION_CARD.get(), TECEItems.ARCANE_ASSEMBLER.get(), 1,
                "block.thaumicenergisticsce.arcane_assembler");
        // AE2WTLib 在场时，无线源质终端与无线奥术合成终端均已加入 WTDefinition，
        // 能量卡与量子桥卡由 AE2WTLib 的 UpgradeHelper 自动登记；这里只需补充通用终端（ItemWUT）的专属卡。
        // 缺 AE2WTLib 时退回独立实现，需自行登记 2 张能量卡。
        if (com.beiwu.thaumicenergisticsce.integration.ae2wtlib.AE2WTIntegration.enabled()) {
            com.beiwu.thaumicenergisticsce.integration.ae2wtlib.AE2WTIntegration.registerUniversalTerminalUpgrades();
        } else {
            Upgrades.add(
                    AEItems.ENERGY_CARD,
                    TECEItems.WIRELESS_ESSENTIA_TERMINAL.get(),
                    2,
                    appeng.core.localization.GuiText.WirelessTerminals.getTranslationKey());
            Upgrades.add(
                    AEItems.ENERGY_CARD,
                    TECEItems.WIRELESS_ARCANE_CRAFTING_TERMINAL.get(),
                    2,
                    appeng.core.localization.GuiText.WirelessTerminals.getTranslationKey());
        }
    }

    /** 卡片 [tooltip] 对整本源质存储元件家族的称呼，所有尺寸共用。 */
    private static final String CELL_UPGRADE_NAME = "item.thaumicenergisticsce.essentia_cell";

    /** 访问卡 [tooltip] 对接口的称呼，方块和部件共用一个名字。 */
    private static final String INTERFACE_UPGRADE_NAME = "block.ae2.interface";

    /** 访问卡 [tooltip] 对无线奥术终端的称呼，用物品自己的名称键。 */
    private static final String ARCANE_TERMINAL_UPGRADE_NAME =
            "item.thaumicenergisticsce.wireless_arcane_crafting_terminal";

    /** 装在电缆上的终端是另一个物品，[tooltip] 行要自己的名称键。 */
    private static final String ARCANE_TERMINAL_PART_UPGRADE_NAME =
            "item.thaumicenergisticsce.arcane_crafting_terminal";
}
