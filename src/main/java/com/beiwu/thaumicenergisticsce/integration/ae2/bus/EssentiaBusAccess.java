package com.beiwu.thaumicenergisticsce.integration.ae2.bus;

import appeng.api.networking.ticking.TickingRequest;
import appeng.api.parts.IPartHost;
import appeng.core.definitions.AEParts;
import appeng.parts.automation.ExportBusPart;
import appeng.parts.automation.ImportBusPart;
import appeng.parts.automation.UpgradeablePart;
import appeng.parts.storagebus.StorageBusPart;
import com.beiwu.thaumicenergisticsce.config.ThEConfig;
import com.beiwu.thaumicenergisticsce.registry.TECEItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ItemLike;

public final class EssentiaBusAccess {
    public static TickingRequest wakeForRecovery(TickingRequest request) {
        return new TickingRequest(request.minTickRate(), request.maxTickRate(), false, request.initialTickRate());
    }

    public static final int SLOT_COUNT = 6;
    public static final int AMOUNT_PER_OPERATION = 8;

    private EssentiaBusAccess() {}

    public static boolean isBus(ItemLike item) {
        var actual = item.asItem();
        return actual == AEParts.IMPORT_BUS.asItem() || actual == AEParts.EXPORT_BUS.asItem()
                || actual == AEParts.STORAGE_BUS.asItem() || isAddonBus(actual);
    }

    // AAE 的复合输入输出总线和 EAE 的扩展输入输出总线都继承 AE2 那两类总线，
    // 靠 id 认，避免为可选模组写死编译期依赖。
    private static final java.util.Set<String> ADDON_BUSES = java.util.Set.of(
            "advanced_ae:import_export_bus_part",
            "advanced_ae:advanced_io_bus_part",
            "advanced_ae:stock_export_bus_part",
            "extendedae:ex_import_bus_part",
            "extendedae:ex_export_bus_part");

    private static boolean isAddonBus(net.minecraft.world.item.Item item) {
        return ADDON_BUSES.contains(
                net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString());
    }

    public static void registerAddonUpgrades() {
        for (String name : ADDON_BUSES) {
            var id = net.minecraft.resources.Identifier.tryParse(name);
            if (id == null) {
                continue;
            }
            var holder = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id).orElse(null);
            if (holder != null) {
                appeng.api.upgrades.Upgrades.add(TECEItems.ESSENTIA_ACCESS_CARD.get(), holder.value(), 1);
            }
        }
    }

    public static boolean hasCard(Object host) {
        return (host instanceof ImportBusPart || host instanceof ExportBusPart || host instanceof StorageBusPart)
                && ((UpgradeablePart) host).getUpgrades().isInstalled(TECEItems.ESSENTIA_ACCESS_CARD.get());
    }

    public static boolean enabled(Object host) {
        return ThEConfig.BUS_ACCESS.get() && hasCard(host);
    }

    public static UpgradeablePart facingBus(ServerLevel level, BlockPos target, Direction face) {
        var hostPos = target.relative(face);
        if (!level.isLoaded(hostPos) || !(level.getBlockEntity(hostPos) instanceof IPartHost host)) {
            return null;
        }
        var part = host.getPart(face.getOpposite());
        return part instanceof UpgradeablePart bus && isBus(bus.getPartItem()) ? bus : null;
    }
}
