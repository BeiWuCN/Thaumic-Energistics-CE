package com.beiwu.thaumicenergisticsce;

import com.beiwu.thaumicenergisticsce.config.ThEConfig;

import appeng.api.AECapabilities;
import appeng.api.features.GridLinkables;
import appeng.api.networking.IInWorldGridNodeHost;

import appeng.api.parts.RegisterPartCapabilitiesEvent;
import appeng.api.stacks.AEKeyType;
import com.beiwu.thaumicenergisticsce.integration.eco.EcoEssentiaMatrices;
import appeng.api.stacks.AEKeyTypes;
import appeng.api.upgrades.Upgrades;
import appeng.core.definitions.AEItems;
import appeng.core.definitions.AEParts;
import appeng.items.tools.powered.WirelessTerminalItem;
import com.leclowndu93150.thaumaturge.api.aspect.AspectCapabilities;
import com.leclowndu93150.thaumaturge.api.aspect.IAspectSource;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaStorage;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaTransport;
import java.util.List;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import com.beiwu.thaumicenergisticsce.blockentity.assembler.BlockEntityArcaneAssembler;
import com.beiwu.thaumicenergisticsce.compat.thaumaturge.TcAura;
import com.beiwu.thaumicenergisticsce.integration.thaumaturge.focus.FocusElements;
import com.beiwu.thaumicenergisticsce.registry.TECEBlockEntities;
import com.beiwu.thaumicenergisticsce.registry.TECEBlocks;
import com.beiwu.thaumicenergisticsce.registry.TECECreativeTab;
import com.beiwu.thaumicenergisticsce.registry.TECEItems;
import com.beiwu.thaumicenergisticsce.registry.TECEMenuTypes;
import com.beiwu.thaumicenergisticsce.integration.ae2.AEssentiaKeyType;
import com.beiwu.thaumicenergisticsce.item.ItemGolemWirelessBackpack;
import com.beiwu.thaumicenergisticsce.registry.TECENetwork;
import com.beiwu.thaumicenergisticsce.registry.capability.ThEItemCapabilities;
import com.beiwu.thaumicenergisticsce.integration.ae2.bus.EssentiaBusStrategies;
import com.beiwu.thaumicenergisticsce.part.PartVisInterface;
import com.beiwu.thaumicenergisticsce.util.ThELog;

@Mod(ThEIds.MODID)
public final class ThaumicEnergisticsCE {
    public ThaumicEnergisticsCE(IEventBus modBus, ModContainer container) {
        if (net.neoforged.fml.loading.FMLEnvironment.getDist().isClient()) {
            com.beiwu.thaumicenergisticsce.client.ThEConfigScreens.register(container);
        }
        ThELog.LOG.info("ThaumicEnergisticsCE loading");
        copyLegacyConfig();
        com.beiwu.thaumicenergisticsce.integration.ae2wtlib.AE2WTIntegration.registerTerminals();
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.SERVER,
                ThEConfig.SPEC, "thaumicenergisticsce-server.toml");

        TECEBlocks.register(modBus);
        TECEItems.register(modBus);
        com.beiwu.thaumicenergisticsce.integration.megacells.MegaEssentiaCells.register(modBus);
        if (net.neoforged.fml.ModList.get().isLoaded("neoecoae")) {
            EcoEssentiaMatrices.register(modBus);
        }
        com.beiwu.thaumicenergisticsce.registry.TECEDataComponents.register(modBus);
        com.beiwu.thaumicenergisticsce.item.WirelessTerminalShortcuts.register();
        TECEBlockEntities.register(modBus);
        TECEMenuTypes.register(modBus);
        TECECreativeTab.register(modBus);
        TECENetwork.register(modBus);
        FocusElements.register(modBus);

        modBus.addListener(this::registerCapabilities);
        modBus.addListener(ThEItemCapabilities::install);
        modBus.addListener(ThaumicEnergisticsCE::registerPartCapabilities);
        modBus.addListener(this::registerKeyTypes);
        modBus.addListener(this::registerRecipeDisplays);
        modBus.addListener(ThaumicEnergisticsCE::registerLootModifiers);
        // 所有注册表都走完自己的 RegisterEvent 之后再补旧 id 别名。
        modBus.addListener(net.neoforged.bus.api.EventPriority.LOWEST, ThaumicEnergisticsCE::registerLegacyAliases);
        modBus.addListener(this::commonSetup);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                com.beiwu.thaumicenergisticsce.compat.thaumaturge.LegacyResearchMigration::onPlayerLoggedIn);

    }

    private static void registerLootModifiers(RegisterEvent event) {
        if (event.getRegistryKey() == net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS) {
            event.register(net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS,
                    ThEIds.id("archaeology_template"),
                    () -> com.beiwu.thaumicenergisticsce.loot.ArchaeologyTemplateModifier.CODEC);
        }
    }

    private static void registerLegacyAliases(RegisterEvent event) {
        var registry = event.getRegistry();
        java.util.Map<String, String> oldPaths = java.util.Map.of(
                "thaumic_crystal", "mystic_crystal",
                "thaumic_crystal_dust", "mystic_crystal_dust",
                "thaumic_circuit_board", "mystic_circuit_board",
                "thaumic_processor", "mystic_processor",
                "thaumic_crystal_block", "mystic_crystal_block",
                "small_thaumic_crystal_bud", "small_mystic_crystal_bud",
                "medium_thaumic_crystal_bud", "medium_mystic_crystal_bud",
                "large_thaumic_crystal_bud", "large_mystic_crystal_bud",
                "thaumic_crystal_cluster", "mystic_crystal_cluster");
        for (var entry : registry.entrySet()) {
            net.minecraft.resources.Identifier loc = entry.getKey().identifier();
            if (loc.getNamespace().equals(ThEIds.MODID)) {
                String oldPath = oldPaths.getOrDefault(loc.getPath(), loc.getPath());
                registry.addAlias(ThEIds.legacyId(oldPath), loc);
                if (!oldPath.equals(loc.getPath())) {
                    registry.addAlias(ThEIds.id(oldPath), loc);
                }
            }
        }
        if (event.getRegistryKey() != net.minecraft.core.registries.Registries.BLOCK
                && event.getRegistryKey() != net.minecraft.core.registries.Registries.ITEM) return;
        java.util.Map.of(
                "perfect_void_crystal_matrix", "flawless_budding_thaumic_crystal",
                "flawed_void_crystal_matrix", "flawed_budding_thaumic_crystal",
                "dulled_mystic_crystal_matrix", "chipped_budding_thaumic_crystal",
                "depleted_mystic_crystal_matrix", "damaged_budding_thaumic_crystal")
                .forEach((oldId, newId) -> registry.addAlias(ThEIds.legacyId(oldId), ThEIds.id(newId)));
    }

    private static void copyLegacyConfig() {
        var dir = net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get();
        var legacy = dir.resolve(ThEIds.LEGACY_MODID + "-server.toml");
        var current = dir.resolve(ThEIds.MODID + "-server.toml");
        if (!java.nio.file.Files.exists(legacy) || java.nio.file.Files.exists(current)) return;
        try {
            java.nio.file.Files.copy(legacy, current);
        } catch (java.io.IOException e) {
            ThELog.LOG.warn("Could not copy legacy config {}", legacy, e);
        }
    }

    private void registerRecipeDisplays(RegisterEvent event) {
        // AE2 supplies this display but does not register its network type in 26.1.13.
        // Thaumaturge sends it when opening an inscriber recipe in the research book.
        if (event.getRegistryKey() == net.minecraft.core.registries.Registries.RECIPE_DISPLAY
                && net.minecraft.core.registries.BuiltInRegistries.RECIPE_DISPLAY
                        .getKey(appeng.recipes.handlers.InscriberRecipeDisplay.TYPE) == null) {
            event.register(net.minecraft.core.registries.Registries.RECIPE_DISPLAY,
                    helper -> helper.register(ThEIds.id("inscriber"),
                            appeng.recipes.handlers.InscriberRecipeDisplay.TYPE));
        }
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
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

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> Upgrades.add(appeng.core.definitions.AEItems.CRAFTING_CARD,
                TECEItems.ESSENTIA_LEVEL_EMITTER.get(), 1));
        event.enqueueWork(() -> {
            if (net.neoforged.fml.ModList.get().isLoaded("neoecoae")) {
                EcoEssentiaMatrices.registerUpgrades();
            }
            GridLinkables.register(
                    TECEItems.GOLEM_WIFI_BACKPACK.get(), ItemGolemWirelessBackpack.LINKABLE_HANDLER);
            GridLinkables.register(
                    TECEItems.WIRELESS_ESSENTIA_TERMINAL.get(),
                    WirelessTerminalItem.LINKABLE_HANDLER);
            GridLinkables.register(
                    TECEItems.WIRELESS_ARCANE_CRAFTING_TERMINAL.get(),
                    WirelessTerminalItem.LINKABLE_HANDLER);
            registerUpgrades();
            com.beiwu.thaumicenergisticsce.integration.ae2.EssentiaContainerStrategy.register();
            if (com.beiwu.thaumicenergisticsce.integration.ae2wtlib.AE2WTIntegration.enabled()) {
                com.beiwu.thaumicenergisticsce.integration.ae2wtlib.AE2WTIntegration.registerUniversalTerminalUpgrades();
            } else {
                Upgrades.add(AEItems.ENERGY_CARD, TECEItems.WIRELESS_ESSENTIA_TERMINAL.get(), 2);
                Upgrades.add(AEItems.ENERGY_CARD, TECEItems.WIRELESS_ARCANE_CRAFTING_TERMINAL.get(), 2);
            }
            EssentiaBusStrategies.register();
            ThELog.LOG.info("ThaumicEnergisticsCE common setup complete");
            com.beiwu.thaumicenergisticsce.recipe.arcane.TerminalWorkbenchVis.register();
        });
    }

    private static void registerUpgrades() {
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

    private void registerKeyTypes(RegisterEvent event) {
        if (event.getRegistryKey() != AEKeyType.REGISTRY_KEY) {
            return;
        }
        AEKeyTypes.register(AEssentiaKeyType.INSTANCE);
        ThELog.LOG.info("Registered the essentia key type with AE2");
    }
}
