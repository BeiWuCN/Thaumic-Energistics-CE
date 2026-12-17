package com.beiwu.thaumicenergisticsce;

import com.beiwu.thaumicenergisticsce.config.ThEConfig;

import appeng.api.features.GridLinkables;

import appeng.api.stacks.AEKeyType;
import com.beiwu.thaumicenergisticsce.integration.eco.EcoEssentiaMatrices;
import appeng.api.stacks.AEKeyTypes;
import appeng.api.upgrades.Upgrades;
import appeng.core.definitions.AEItems;
import appeng.items.tools.powered.WirelessTerminalItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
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

        modBus.addListener(ThECapabilities::registerCapabilities);
        modBus.addListener(ThEItemCapabilities::install);
        modBus.addListener(ThECapabilities::registerPartCapabilities);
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
            ThEUpgrades.registerUpgrades();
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

    private void registerKeyTypes(RegisterEvent event) {
        if (event.getRegistryKey() != AEKeyType.REGISTRY_KEY) {
            return;
        }
        AEKeyTypes.register(AEssentiaKeyType.INSTANCE);
        ThELog.LOG.info("Registered the essentia key type with AE2");
    }
}
