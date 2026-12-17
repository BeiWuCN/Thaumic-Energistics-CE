package com.beiwu.thaumicenergisticsce;
import com.beiwu.thaumicenergisticsce.config.ThEConfig;
import java.util.ArrayList;

import appeng.api.features.GridLinkables;
import appeng.api.parts.PartModels;
import appeng.api.stacks.AEKeyType;
import com.beiwu.thaumicenergisticsce.integration.eco.EcoEssentiaMatrices;
import appeng.api.stacks.AEKeyTypes;
import appeng.items.tools.powered.WirelessTerminalItem;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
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
import com.beiwu.thaumicenergisticsce.interfaceaccess.EssentiaInterfaceRegistry;
import com.beiwu.thaumicenergisticsce.part.PartArcaneCraftingTerminal;
import com.beiwu.thaumicenergisticsce.part.PartEssentiaLevelEmitter;
import com.beiwu.thaumicenergisticsce.part.PartEssentiaTerminal;
import com.beiwu.thaumicenergisticsce.part.PartFluxTransferInterface;
import com.beiwu.thaumicenergisticsce.part.PartVisInterface;
import com.beiwu.thaumicenergisticsce.util.ThELog;

/**
 * Thaumic Energistics：把 [Thaumaturge] 的源质接到 [Applied Energistics 2] 的 [ME 网络]。
 * 目标：Minecraft 1.21.1、NeoForge 21.1.250、Thaumaturge、AE2 19.2.x。奥术自动合成走
 * [Knowledge Inscriber]：它把一份原料网格当作 [AE2] [样板] 存进知识核心，再公布这些配方，
 * 用环境 vis 运行。
 */
@Mod(ThEIds.MODID)
public final class ThaumicEnergisticsCE {
    public ThaumicEnergisticsCE(IEventBus modBus, ModContainer container) {
        com.beiwu.thaumicenergisticsce.integration.ae2wtlib.AE2WTIntegration.registerTerminals();
        ThELog.LOG.info("ThaumicEnergisticsCE loading");
        copyLegacyConfig();
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.SERVER,
                com.beiwu.thaumicenergisticsce.config.ThEConfig.SPEC);
        // Guarded so the dedicated server never resolves NeoForge's client-only screen class.
        if (net.neoforged.fml.loading.FMLEnvironment.dist == net.neoforged.api.distmarker.Dist.CLIENT) {
            com.beiwu.thaumicenergisticsce.client.ThEConfigScreens.register(container);
        }

        TECEBlocks.register(modBus);
        TECEItems.register(modBus);
        if (net.neoforged.fml.ModList.get().isLoaded("neoecoae")) {
            EcoEssentiaMatrices.register(modBus);
        }
        com.beiwu.thaumicenergisticsce.integration.megacells.MegaEssentiaCells.register(modBus);
        com.beiwu.thaumicenergisticsce.item.WirelessTerminalShortcuts.register();
        com.beiwu.thaumicenergisticsce.registry.TECEDataComponents.register(modBus);
        TECEBlockEntities.register(modBus);
        TECEMenuTypes.register(modBus);
        TECECreativeTab.register(modBus);
        TECENetwork.register(modBus);
        FocusElements.register(modBus);

        modBus.addListener(ThECapabilities::registerCapabilities);
        modBus.addListener(ThEItemCapabilities::install);
        modBus.addListener(ThECapabilities::registerPartCapabilities);
        modBus.addListener(this::registerKeyTypes);

        modBus.addListener(ThaumicEnergisticsCE::registerLootModifiers);
        // 所有注册表都走完自己的 RegisterEvent 之后再补旧 id 别名。
        modBus.addListener(net.neoforged.bus.api.EventPriority.LOWEST, ThaumicEnergisticsCE::registerLegacyAliases);
        modBus.addListener(this::commonSetup);
        NeoForge.EVENT_BUS.addListener(
                com.beiwu.thaumicenergisticsce.compat.thaumaturge.LegacyResearchMigration::onPlayerLoggedIn);

        registerPartModels();
        // [ME 接口] 的访问卡挂游戏总线，不挂网格的可 tick 对象：[AE2] 在卡片进出时不发通知。
        // 见 [EssentiaInterfaceRegistry]。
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
            ResourceLocation loc = entry.getKey().location();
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

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            if (net.neoforged.fml.ModList.get().isLoaded("neoecoae")) {
                EcoEssentiaMatrices.registerUpgrades();
            }
            // 跳过会静默破坏内存卡绑定；要在物品注册之后跑。
            GridLinkables.register(
                    TECEItems.GOLEM_WIFI_BACKPACK.get(), ItemGolemWirelessBackpack.LINKABLE_HANDLER);
            GridLinkables.register(
                    TECEItems.WIRELESS_ESSENTIA_TERMINAL.get(),
                    WirelessTerminalItem.LINKABLE_HANDLER);
            // 访问点的链接槽按物品查这张表，未注册的终端放不进去，静默破坏同上一行。
            GridLinkables.register(
                    TECEItems.WIRELESS_ARCANE_CRAFTING_TERMINAL.get(),
                    WirelessTerminalItem.LINKABLE_HANDLER);
            ThEUpgrades.registerUpgrades();
            com.beiwu.thaumicenergisticsce.integration.ae2.bus.EssentiaBusStrategies.register();
            // 让 AE2 认得「安瓿里装着什么」：过滤槽、分区槽都走这一条。
            com.beiwu.thaumicenergisticsce.integration.ae2.EssentiaContainerStrategy.register();
            com.beiwu.thaumicenergisticsce.item.QuantumTerminalSupport.registerUpgrades();
            ThELog.LOG.info("ThaumicEnergisticsCE common setup complete");
            // 不注册，每次终端合成都以 PAYMENT_UNAVAILABLE 失败。见 [TerminalWorkbenchVis]。
            com.beiwu.thaumicenergisticsce.recipe.arcane.TerminalWorkbenchVis.register();
        });
    }

    /**
     * 把源质键类型加进 [AE2] 注册表。不能放在 mod 构造函数里：{@code AEKeyType} 是注册表对象，
     * [AE2] 建好注册表之前注册会抛异常。
     */
    private void registerKeyTypes(RegisterEvent event) {
        if (event.getRegistryKey() != AEKeyType.REGISTRY_KEY) {
            return;
        }
        AEKeyTypes.register(AEssentiaKeyType.INSTANCE);
        ThELog.LOG.info("Registered the essentia key type with AE2");
    }
    private static void registerPartModels() {
        List<ResourceLocation> models = new ArrayList<>();
        models.addAll(PartEssentiaTerminal.MODEL_LOCATIONS);
        models.addAll(PartFluxTransferInterface.MODEL_LOCATIONS);
        models.addAll(PartEssentiaLevelEmitter.MODEL_LOCATIONS);
        models.addAll(PartArcaneCraftingTerminal.MODEL_LOCATIONS);
        // [P2P] 部件用 [AE2] 自己的 [P2P] 模型集绘制，含状态模型。
        models.addAll(PartVisInterface.MODEL_LOCATIONS);
        PartModels.registerModels(models);
    }

    /**
     * 没有 {@code IN_WORLD_GRID_NODE_HOST}，机器自成一张孤立网格，[ME 终端] 看不见它。
     */}
