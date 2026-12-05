package com.beiwu.thaumicenergistics_ce.integration.eco;

import appeng.api.upgrades.Upgrades;
import appeng.core.definitions.AEItems;
import cn.dancingsnow.neoecoae.all.NERegistries;
import cn.dancingsnow.neoecoae.api.ECOTier;
import cn.dancingsnow.neoecoae.api.client.ECOCellModels;
import cn.dancingsnow.neoecoae.api.storage.ECOCellType;
import cn.dancingsnow.neoecoae.items.ECOStorageCellItem;
import com.beiwu.thaumicenergistics_ce.ThEIds;
import com.beiwu.thaumicenergistics_ce.integration.ae2.AEssentiaKeyType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

public final class EcoEssentiaMatrices {
    private static final DeferredRegister<ECOCellType> CELL_TYPES =
            DeferredRegister.create(NERegistries.Keys.CELL_TYPE, ThEIds.MODID);
    private static final DeferredHolder<ECOCellType, ECOCellType> ESSENTIA_TYPE = CELL_TYPES.register(
            "essentia", () -> new ECOCellType(AEssentiaKeyType.INSTANCE.getDescription(), 63));

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ThEIds.MODID);
    private static final DeferredItem<Item> HOUSING = ITEMS.registerSimpleItem("eco_essentia_matrix_housing");
    private static final List<DeferredItem<ECOStorageCellItem>> MATRICES = List.of(
            matrix("l4", ECOTier.L4, Rarity.UNCOMMON),
            matrix("l6", ECOTier.L6, Rarity.RARE),
            matrix("l9", ECOTier.L9, Rarity.EPIC));

    private EcoEssentiaMatrices() {}

    private static DeferredItem<ECOStorageCellItem> matrix(String tierName, ECOTier tier, Rarity rarity) {
        return ITEMS.registerItem("eco_essentia_matrix_" + tierName,
                properties -> new ECOStorageCellItem(properties, tier, () -> AEssentiaKeyType.INSTANCE, ESSENTIA_TYPE),
                () -> new Item.Properties().stacksTo(1).rarity(rarity));
    }

    public static void register(IEventBus bus) {
        CELL_TYPES.register(bus);
        ITEMS.register(bus);
    }

    public static void registerUpgrades() {
        for (var matrix : MATRICES) {
            ECOCellModels.register(matrix.get(), Identifier.fromNamespaceAndPath(
                    ThEIds.MODID, "block/eco/" + matrix.getId().getPath()));
        }
        for (var matrix : MATRICES) {
            Upgrades.add(AEItems.INVERTER_CARD, matrix.get(), 1, "item.thaumicenergistics_ce.essentia_cell");
            Upgrades.add(AEItems.VOID_CARD, matrix.get(), 1, "item.thaumicenergistics_ce.essentia_cell");
        }
    }

    public static void display(CreativeModeTab.Output output) {
        output.accept(HOUSING.get());
        MATRICES.forEach(matrix -> output.accept(matrix.get()));
    }
}
