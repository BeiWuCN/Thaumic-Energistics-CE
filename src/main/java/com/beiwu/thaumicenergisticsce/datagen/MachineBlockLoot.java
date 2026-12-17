package com.beiwu.thaumicenergisticsce.datagen;

import com.beiwu.thaumicenergisticsce.registry.TECEBlocks;
import java.util.List;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;

final class MachineBlockLoot extends BlockLootSubProvider {
    MachineBlockLoot(HolderLookup.Provider registries) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), registries);
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return List.of(
                TECEBlocks.ALCHEMY_PROVIDER.get(),
                TECEBlocks.ALCHEMY_PROVIDER_CONNECTION.get(),
                TECEBlocks.ARCANE_ASSEMBLER.get(),
                TECEBlocks.DISTILLATION_ENCODER.get(),
                TECEBlocks.ESSENTIA_CELL_WORKBENCH.get(),
                TECEBlocks.ESSENTIA_VIBRATION_CHAMBER.get(),
                TECEBlocks.GACHA_BOX.get(),
                TECEBlocks.GACHA_BOX_AGGREGATOR.get(),
                TECEBlocks.INFUSION_PROVIDER.get(),
                TECEBlocks.KNOWLEDGE_INSCRIBER.get(),
                TECEBlocks.OCCULT_MONITOR.get(),
                TECEBlocks.ALKUSURE86_FUMO.get(),
                TECEBlocks.BEIWU_CN_FUMO.get(),
                TECEBlocks.XIAO_LENG_FUMO.get());
    }

    @Override
    protected void generate() {
        getKnownBlocks().forEach(this::dropSelf);
    }
}
