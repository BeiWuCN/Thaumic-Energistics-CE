package com.beiwu.thaumicenergisticsce;
import com.beiwu.thaumicenergisticsce.config.ThEConfig;
import java.util.ArrayList;

import appeng.api.AECapabilities;
import appeng.api.features.GridLinkables;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.parts.PartModels;
import appeng.api.parts.RegisterPartCapabilitiesEvent;
import appeng.api.stacks.AEKeyType;
import com.beiwu.thaumicenergisticsce.integration.eco.EcoEssentiaMatrices;
import appeng.api.stacks.AEKeyTypes;
import appeng.api.upgrades.Upgrades;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.core.definitions.AEParts;
import appeng.items.tools.powered.WirelessTerminalItem;
import com.leclowndu93150.thaumaturge.api.aspect.AspectCapabilities;
import com.leclowndu93150.thaumaturge.api.aspect.IAspectSource;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaStorage;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaTransport;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.RegisterEvent;
import com.beiwu.thaumicenergisticsce.blockentity.assembler.BlockEntityArcaneAssembler;
import com.beiwu.thaumicenergisticsce.compat.thaumaturge.TcAura;
import com.beiwu.thaumicenergisticsce.integration.thaumaturge.focus.AEWrenchActions;
import com.beiwu.thaumicenergisticsce.integration.thaumaturge.focus.FocusElements;
import com.beiwu.thaumicenergisticsce.registry.TECEBlockEntities;
import com.beiwu.thaumicenergisticsce.registry.TECEBlocks;
import com.beiwu.thaumicenergisticsce.registry.TECECreativeTab;
import com.beiwu.thaumicenergisticsce.registry.TECEItems;
import com.beiwu.thaumicenergisticsce.registry.TECEMenuTypes;
import com.beiwu.thaumicenergisticsce.integration.ae2.AEssentiaKeyType;
import com.beiwu.thaumicenergisticsce.integration.jade.FluxTransferStatusProvider;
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

        modBus.addListener(this::registerCapabilities);
        modBus.addListener(ThEItemCapabilities::install);
        modBus.addListener(ThaumicEnergisticsCE::registerPartCapabilities);
        modBus.addListener(this::registerKeyTypes);

        modBus.addListener(ThaumicEnergisticsCE::registerLootModifiers);
        // 所有注册表都走完自己的 RegisterEvent 之后再补旧 id 别名。
        modBus.addListener(net.neoforged.bus.api.EventPriority.LOWEST, ThaumicEnergisticsCE::registerLegacyAliases);
        modBus.addListener(this::commonSetup);
        NeoForge.EVENT_BUS.addListener(
                com.beiwu.thaumicenergisticsce.compat.thaumaturge.LegacyResearchMigration::onPlayerLoggedIn);

        registerPartModels();
        // [tooltip] 的服务端那一半走 [AE2] 部件注册表，[Jade] 只看得到方块实体。
        FluxTransferStatusProvider.register();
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

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerItem(Capabilities.EnergyStorage.ITEM,
                (stack, context) -> new appeng.items.tools.powered.powersink.PoweredItemCapabilities(
                        stack, (appeng.api.implementations.items.IAEItemPowerStorage) stack.getItem()),
                TECEItems.WIRELESS_ESSENTIA_TERMINAL.get(),
                TECEItems.WIRELESS_ARCANE_CRAFTING_TERMINAL.get());
        com.beiwu.thaumicenergisticsce.integration.ae2.patternprovider.PatternProviderAddonCompat.registerBlocks(event);
        event.registerBlockEntity(EssentiaCapabilities.STORAGE,
                appeng.core.definitions.AEBlockEntities.PATTERN_PROVIDER.get(),
                (provider, side) -> side == null ? null
                        : ((com.beiwu.thaumicenergisticsce.integration.ae2.patternprovider.EssentiaPatternProvider)
                                provider.getLogic()).essentiaReturnStorage());
        // 只实现接口不够，[能力] 不注册就不生效。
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

        // [AE2] 只把自己家的方块实体桥接到 FE，[Jade] 的能量条读这个 [能力] 返回的值。
        // 不列出就两边都看不到箱子的储备。
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                TECEBlockEntities.GACHA_BOX.get(),
                (blockEntity, context) -> blockEntity.getEnergyStorage(context));

        // STORAGE [能力] 与 [Thaumaturge] 罐子暴露的同一个，管道和邻居照同一个处理。
        event.registerBlockEntity(
                EssentiaCapabilities.STORAGE,
                TECEBlockEntities.ALCHEMY_PROVIDER.get(),
                (blockEntity, context) -> (IEssentiaStorage)
                        blockEntity);

        // 对邻居来说是容器：挨着的罐子会被填满，挨着的蒸馏器会被抽空。
        event.registerBlockEntity(
                EssentiaCapabilities.STORAGE,
                TECEBlockEntities.ALCHEMY_PROVIDER_CONNECTION.get(),
                (blockEntity, context) -> (IEssentiaStorage)
                        blockEntity);

        // STORAGE + TRANSPORT 源质才推得进来；吸取为通配，见类注释。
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
                EssentiaCapabilities.CONDUIT,
                TECEBlockEntities.GACHA_BOX.get(),
                (blockEntity, context) -> blockEntity.essentiaTransport(context));
        event.registerBlockEntity(
                EssentiaCapabilities.CONDUIT,
                TECEBlockEntities.ESSENTIA_VIBRATION_CHAMBER.get(),
                (blockEntity, context) -> blockEntity);

        // 注魔祭坛抽源质时扫的就是 Aspect CONTAINER 这个 [能力]。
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

    /**
     * TECE 自己的部件走 [AE2] 自己的事件暴露：部件不是方块实体，查找走线缆总线。
     * 监听器要交给总线，只能写成静态。
     */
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
            registerUpgrades();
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
     * 告诉 [AE2] 本 mod 的机器和存储元件收哪些升级卡。不注册，槽位会显示 [AE2] 的 "available upgrades" 表头，
     * 下面空着，那张表来自 [AE2] 自己的注册表。
     */
    private static void registerUpgrades() {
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
