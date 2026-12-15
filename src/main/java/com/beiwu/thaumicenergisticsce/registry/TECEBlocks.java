package com.beiwu.thaumicenergisticsce.registry;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.AmethystBlock;
import net.minecraft.world.level.block.AmethystClusterBlock;
import com.beiwu.thaumicenergisticsce.block.BlockThaumicCrystalMatrix;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import com.beiwu.thaumicenergisticsce.ThEIds;
import com.beiwu.thaumicenergisticsce.block.BlockArcaneAssembler;
import com.beiwu.thaumicenergisticsce.block.BlockBeiWuCnFumo;
import com.beiwu.thaumicenergisticsce.block.BlockDecorativeFigure;
import com.beiwu.thaumicenergisticsce.block.BlockDistillationEncoder;
import com.beiwu.thaumicenergisticsce.block.BlockEssentiaCellWorkbench;
import com.beiwu.thaumicenergisticsce.block.BlockGachaBox;
import com.beiwu.thaumicenergisticsce.block.BlockGachaBoxAggregator;
import com.beiwu.thaumicenergisticsce.block.BlockAlchemyProvider;
import com.beiwu.thaumicenergisticsce.block.BlockAlchemyProviderConnection;
import com.beiwu.thaumicenergisticsce.block.BlockEssentiaVibrationChamber;
import com.beiwu.thaumicenergisticsce.block.BlockOccultMonitor;
import com.beiwu.thaumicenergisticsce.block.BlockInfusionProvider;
import com.beiwu.thaumicenergisticsce.block.BlockKnowledgeInscriber;

public final class TECEBlocks {
    public static final DeferredRegister.Blocks REGISTRY = DeferredRegister.createBlocks(ThEIds.MODID);

    public static final DeferredBlock<AmethystBlock> THAUMIC_CRYSTAL_BLOCK =
            REGISTRY.registerBlock("thaumic_crystal_block", AmethystBlock::new,
                    () -> crystalProperties().strength(1.5F));
    public static final DeferredBlock<BlockThaumicCrystalMatrix>
            FLAWLESS_BUDDING_THAUMIC_CRYSTAL = matrix("flawless_budding_thaumic_crystal"),
            FLAWED_BUDDING_THAUMIC_CRYSTAL = matrix("flawed_budding_thaumic_crystal"),
            CHIPPED_BUDDING_THAUMIC_CRYSTAL = matrix("chipped_budding_thaumic_crystal"),
            DAMAGED_BUDDING_THAUMIC_CRYSTAL = matrix("damaged_budding_thaumic_crystal");
    public static final DeferredBlock<AmethystClusterBlock>
            SMALL_THAUMIC_CRYSTAL_BUD = bud("small_thaumic_crystal_bud", 3.0F, 4.0F),
            MEDIUM_THAUMIC_CRYSTAL_BUD = bud("medium_thaumic_crystal_bud", 4.0F, 3.0F),
            LARGE_THAUMIC_CRYSTAL_BUD = bud("large_thaumic_crystal_bud", 5.0F, 3.0F),
            THAUMIC_CRYSTAL_CLUSTER = bud("thaumic_crystal_cluster", 7.0F, 3.0F);

    private static BlockBehaviour.Properties crystalProperties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE)
                .strength(1.5F).sound(SoundType.AMETHYST).requiresCorrectToolForDrops();
    }

    private static DeferredBlock<BlockThaumicCrystalMatrix> matrix(String id) {
        return REGISTRY.registerBlock(id, BlockThaumicCrystalMatrix::new,
                () -> crystalProperties().strength(3.0F).randomTicks());
    }

    private static DeferredBlock<AmethystClusterBlock> bud(
            String id, float height, float width) {
        return REGISTRY.registerBlock(id,
                // 26.1 uses full width; AE2's argument is the inset from each edge.
                properties -> new AmethystClusterBlock(height, 16.0F - 2.0F * width, properties),
                () -> crystalProperties().noOcclusion().lightLevel(state -> 3));
    }

    private static final BlockBehaviour.Properties ASSEMBLER_PROPERTIES = BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(3.5F, 8.0F)
            .sound(SoundType.METAL)
            .requiresCorrectToolForDrops()
            .noOcclusion();

    public static final DeferredBlock<BlockArcaneAssembler> ARCANE_ASSEMBLER = REGISTRY.registerBlock(
            "arcane_assembler",
            BlockArcaneAssembler::new,
            () -> ASSEMBLER_PROPERTIES);

    private static final BlockBehaviour.Properties INSCRIBER_PROPERTIES = BlockBehaviour.Properties.of()
            .mapColor(MapColor.WOOD)
            .strength(2.5F, 6.0F)
            .sound(SoundType.WOOD)
            .requiresCorrectToolForDrops();

    public static final DeferredBlock<BlockKnowledgeInscriber> KNOWLEDGE_INSCRIBER = REGISTRY.registerBlock(
            "knowledge_inscriber",
            BlockKnowledgeInscriber::new,
            () -> INSCRIBER_PROPERTIES);

    public static final DeferredBlock<BlockEssentiaCellWorkbench> ESSENTIA_CELL_WORKBENCH = REGISTRY.registerBlock(
            "essentia_cell_workbench",
            BlockEssentiaCellWorkbench::new,
            properties -> properties
                    .mapColor(MapColor.METAL)
                    .strength(2.5F, 6.0F)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops());

    private static final BlockBehaviour.Properties VIBRATION_PROPERTIES = BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(3.0F, 7.0F)
            .sound(SoundType.METAL)
            .requiresCorrectToolForDrops();

    public static final DeferredBlock<BlockEssentiaVibrationChamber> ESSENTIA_VIBRATION_CHAMBER =
            REGISTRY.registerBlock(
                    "essentia_vibration_chamber",
                    BlockEssentiaVibrationChamber::new,
                    () -> VIBRATION_PROPERTIES);

    public static final DeferredBlock<BlockAlchemyProvider> ALCHEMY_PROVIDER = REGISTRY.registerBlock(
            "alchemy_provider",
            BlockAlchemyProvider::new,
            properties -> properties
                    .mapColor(MapColor.METAL)
                    .strength(3.0F, 7.0F)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops());

    public static final DeferredBlock<BlockInfusionProvider> INFUSION_PROVIDER = REGISTRY.registerBlock(
            "infusion_provider",
            BlockInfusionProvider::new,
            properties -> properties
                    .mapColor(MapColor.METAL)
                    .strength(3.0F, 7.0F)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops());

    public static final DeferredBlock<BlockDistillationEncoder> DISTILLATION_ENCODER = REGISTRY.registerBlock(
            "distillation_encoder",
            BlockDistillationEncoder::new,
            properties -> properties
                    .mapColor(MapColor.METAL)
                    .strength(3.0F, 7.0F)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops());

    public static final DeferredBlock<BlockOccultMonitor> OCCULT_MONITOR = REGISTRY.registerBlock(
            "occult_monitor",
            BlockOccultMonitor::new,
            properties -> properties
                    .mapColor(MapColor.METAL)
                    .strength(3.0F, 7.0F)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
                    .noOcclusion());

    public static final DeferredBlock<BlockAlchemyProviderConnection> ALCHEMY_PROVIDER_CONNECTION =
            REGISTRY.registerBlock(
                    "alchemy_provider_connection",
                    BlockAlchemyProviderConnection::new,
                    properties -> properties
                            .mapColor(MapColor.METAL)
                            .strength(2.0F, 6.0F)
                            .sound(SoundType.METAL)
                            .requiresCorrectToolForDrops()
                            .noOcclusion());

    public static final DeferredBlock<BlockDecorativeFigure> ALKUSURE86_FUMO = REGISTRY.registerBlock(
            "alkusure86fumo",
            BlockDecorativeFigure::new,
            properties -> properties
                    .mapColor(MapColor.WOOL)
                    .strength(0.5F)
                    .sound(SoundType.WOOL)
                    .noOcclusion());

    public static final DeferredBlock<BlockBeiWuCnFumo> BEIWU_CN_FUMO = REGISTRY.registerBlock(
            "beiwu_cn_fumo",
            BlockBeiWuCnFumo::new,
            properties -> properties
                    .mapColor(MapColor.WOOL)
                    .strength(0.5F)
                    .sound(SoundType.WOOL)
                    .noOcclusion());

    public static final DeferredBlock<BlockDecorativeFigure> XIAO_LENG_FUMO = REGISTRY.registerBlock(
            "xiao_leng_fumo",
            BlockDecorativeFigure::new,
            properties -> properties
                    .mapColor(MapColor.WOOL)
                    .strength(0.5F)
                    .sound(SoundType.WOOL)
                    .noOcclusion());

    public static final DeferredBlock<BlockGachaBox> GACHA_BOX = REGISTRY.registerBlock(
            "gacha_box",
            BlockGachaBox::new,
            properties -> properties
                    .mapColor(MapColor.METAL)
                    .strength(3.5F, 8.0F)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
                    .noOcclusion());

    public static final DeferredBlock<com.beiwu.thaumicenergisticsce.block.BlockGachaBoxSpace> GACHA_BOX_SPACE = REGISTRY.registerBlock(
            "gacha_box_space", com.beiwu.thaumicenergisticsce.block.BlockGachaBoxSpace::new,
            properties -> properties.mapColor(MapColor.METAL).strength(3.5F, 8.0F)
                    .sound(SoundType.METAL).noOcclusion().noLootTable()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));

    public static final DeferredBlock<BlockGachaBoxAggregator> GACHA_BOX_AGGREGATOR = REGISTRY.registerBlock(
            "gacha_box_aggregator",
            BlockGachaBoxAggregator::new,
            properties -> properties
                    .mapColor(MapColor.METAL)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
                    .noOcclusion());

    private TECEBlocks() {}

    public static void register(IEventBus modBus) {
        REGISTRY.register(modBus);
    }
}
