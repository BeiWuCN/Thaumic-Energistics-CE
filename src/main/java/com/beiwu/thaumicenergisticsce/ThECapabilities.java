package com.beiwu.thaumicenergisticsce;

import appeng.api.AECapabilities;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.parts.RegisterPartCapabilitiesEvent;
import com.beiwu.thaumicenergisticsce.compat.thaumaturge.TcAura;
import com.beiwu.thaumicenergisticsce.part.PartVisInterface;
import com.beiwu.thaumicenergisticsce.registry.TECEBlockEntities;
import com.beiwu.thaumicenergisticsce.registry.TECEItems;
import com.leclowndu93150.thaumaturge.api.aspect.AspectCapabilities;
import com.leclowndu93150.thaumaturge.api.aspect.IAspectSource;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaStorage;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaTransport;
import java.util.List;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

final class ThECapabilities {
    private ThECapabilities() {}

    static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerItem(Capabilities.Energy.ITEM,
                (stack, access) -> new appeng.items.tools.powered.powersink.PoweredItemCapabilities(
                        access, stack.getItem(), (appeng.api.implementations.items.IAEItemPowerStorage) stack.getItem()),
                TECEItems.WIRELESS_ESSENTIA_TERMINAL.get(),
                TECEItems.WIRELESS_ARCANE_CRAFTING_TERMINAL.get());
        com.beiwu.thaumicenergisticsce.integration.ae2.patternprovider.PatternProviderAddonCompat.registerBlocks(event);
        event.registerBlockEntity(EssentiaCapabilities.STORAGE,
                appeng.core.definitions.AEBlockEntities.PATTERN_PROVIDER.get(),
                (provider, side) -> side == null ? null
                        : ((com.beiwu.thaumicenergisticsce.integration.ae2.patternprovider.EssentiaPatternProvider)
                                provider.getLogic()).essentiaReturnStorage());
        for (BlockEntityType<?> type : List.of(
                TECEBlockEntities.ARCANE_ASSEMBLER.get(),
                TECEBlockEntities.ESSENTIA_VIBRATION_CHAMBER.get(),
                TECEBlockEntities.ALCHEMY_PROVIDER.get(),
                TECEBlockEntities.INFUSION_PROVIDER.get(),
                TECEBlockEntities.OCCULT_MONITOR.get(),
                TECEBlockEntities.GACHA_BOX.get())) {
            event.registerBlockEntity(
                    AECapabilities.IN_WORLD_GRID_NODE_HOST,
                    type,
                    (blockEntity, context) -> (IInWorldGridNodeHost) blockEntity);
        }

        event.registerBlockEntity(
                EssentiaCapabilities.STORAGE,
                TECEBlockEntities.ALCHEMY_PROVIDER.get(),
                (blockEntity, context) -> (IEssentiaStorage)
                        blockEntity);

        event.registerBlockEntity(
                EssentiaCapabilities.STORAGE,
                TECEBlockEntities.ALCHEMY_PROVIDER_CONNECTION.get(),
                (blockEntity, context) -> (IEssentiaStorage)
                        blockEntity);

        event.registerBlockEntity(
                EssentiaCapabilities.STORAGE,
                TECEBlockEntities.ESSENTIA_VIBRATION_CHAMBER.get(),
                (blockEntity, context) -> (IEssentiaStorage)
                        blockEntity);
        event.registerBlockEntity(
                EssentiaCapabilities.TRANSPORT,
                TECEBlockEntities.ESSENTIA_VIBRATION_CHAMBER.get(),
                (blockEntity, context) -> (IEssentiaTransport)
                        blockEntity);

        event.registerBlockEntity(
                EssentiaCapabilities.TRANSPORT,
                TECEBlockEntities.GACHA_BOX.get(),
                (blockEntity, context) -> blockEntity.essentiaTransport(context));

        event.registerBlockEntity(
                Capabilities.Energy.BLOCK,
                TECEBlockEntities.GACHA_BOX.get(),
                (blockEntity, context) -> blockEntity.getEnergyStorage(context));

        event.registerBlockEntity(
                AspectCapabilities.CONTAINER,
                com.leclowndu93150.thaumaturge.registry.TTBlockEntities.ESSENTIA_RESERVOIR.get(),
                (reservoir, side) -> side == null
                        ? new com.beiwu.thaumicenergisticsce.compat.thaumaturge.ReservoirInfusionSource(reservoir)
                        : null);
        event.registerBlockEntity(
                AspectCapabilities.CONTAINER,
                TECEBlockEntities.INFUSION_PROVIDER.get(),
                (blockEntity, context) -> (IAspectSource)
                        blockEntity);
    }

    public static void registerPartCapabilities(RegisterPartCapabilitiesEvent event) {
        com.beiwu.thaumicenergisticsce.integration.ae2.patternprovider.PatternProviderAddonCompat.registerParts(event);
        event.register(EssentiaCapabilities.STORAGE,
                (appeng.parts.crafting.PatternProviderPart provider, net.minecraft.core.Direction side) -> side == null ? null
                        : ((com.beiwu.thaumicenergisticsce.integration.ae2.patternprovider.EssentiaPatternProvider)
                                provider.getLogic()).essentiaReturnStorage(),
                appeng.parts.crafting.PatternProviderPart.class);
        TcAura.registerVisSource(event, PartVisInterface.class);
    }
}
