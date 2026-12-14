package com.beiwu.thaumicenergistics_ce.recipe.arcane;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergistics_ce.util.ThEItemTags;

final class ArcanePatternTags {

    private ArcanePatternTags() {}

    static ItemStack toItem(ThEArcanePattern pattern, HolderLookup.Provider registries) {
        ItemStack stack = new ItemStack(com.beiwu.thaumicenergistics_ce.registry.TECEItems.ARCANE_PATTERN.get());
        CompoundTag tag = new CompoundTag();
        tag.put("Pattern", save(pattern, registries));
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    static @Nullable ThEArcanePattern ofItem(ItemStack stack, HolderLookup.Provider registries) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!tag.contains("Pattern")) {
            return null;
        }
        return load(registries, tag.getCompoundOrEmpty("Pattern"));
    }

    static CompoundTag save(ThEArcanePattern pattern, HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.put("Output", ThEItemTags.save(pattern.result(), registries));

        ListTag gridTag = new ListTag();
        for (ItemStack stack : pattern.grid()) {
            gridTag.add(stack.isEmpty() ? new CompoundTag() : ThEItemTags.save(stack, registries));
        }
        tag.put("Grid", gridTag);
        tag.putInt("GridWidth", pattern.gridWidth());
        tag.putInt("GridHeight", pattern.gridHeight());

        ListTag tagTag = new ListTag();
        for (int cell = 0; cell < ThEArcanePattern.MAX_GRID; cell++) {
            TagKey<Item> cellTag = pattern.cellTag(cell);
            tagTag.add(StringTag.valueOf(cellTag == null ? "" : cellTag.location().toString()));
        }
        tag.put("CellTags", tagTag);

        ListTag aspectTag = new ListTag();
        for (AspectInstance entry : pattern.crystals().entries()) {
            CompoundTag entryTag = new CompoundTag();
            entryTag.putString("Aspect", entry.aspect().getKey().identifier().toString());
            entryTag.putInt("Amount", entry.amount());
            aspectTag.add(entryTag);
        }
        tag.put("Crystals", aspectTag);

        tag.putInt("BaseVis", pattern.baseVis());
        tag.putBoolean("Substitution", pattern.substitution());
        if (pattern.research() != null) {
            tag.putString("Research", pattern.research().toString());
        }
        if (pattern.researchStage() != null) {
            tag.putInt("ResearchStage", pattern.researchStage());
        }
        if (pattern.negateResearch()) {
            tag.putBoolean("NegateResearch", true);
        }
        return tag;
    }

    static @Nullable ThEArcanePattern load(HolderLookup.Provider registries, CompoundTag tag) {
        if (!tag.contains("Output")) {
            return null;
        }
        ItemStack output = ThEItemTags.load(tag.getCompoundOrEmpty("Output"), registries);
        if (output.isEmpty()) {
            return null;
        }

        List<ItemStack> grid = new ArrayList<>();
        ListTag gridTag = tag.getListOrEmpty("Grid");
        for (int i = 0; i < gridTag.size(); i++) {
            CompoundTag cell = gridTag.getCompoundOrEmpty(i);
            grid.add(cell.isEmpty() ? ItemStack.EMPTY : ThEItemTags.load(cell, registries));
        }
        if (grid.isEmpty()) {
            return null;
        }

        AspectList crystals = AspectList.EMPTY;
        HolderLookup.RegistryLookup<IAspect> lookup =
                registries.lookup(IAspect.REGISTRY_KEY).orElse(null);
        if (lookup != null) {
            ListTag aspectTag = tag.getListOrEmpty("Crystals");
            for (int i = 0; i < aspectTag.size(); i++) {
                CompoundTag entryTag = aspectTag.getCompoundOrEmpty(i);
                Identifier id = Identifier.tryParse(entryTag.getStringOr("Aspect", ""));
                if (id == null) {
                    continue;
                }
                Holder<IAspect> holder = lookup
                        .get(ResourceKey.create(IAspect.REGISTRY_KEY, id))
                        .orElse(null);
                if (holder != null) {
                    crystals = crystals.add(holder, Math.max(1, entryTag.getIntOr("Amount", 0)));
                }
            }
        }

        Identifier research =
                tag.contains("Research") ? Identifier.tryParse(tag.getStringOr("Research", "")) : null;
        Integer stage = tag.contains("ResearchStage") ? tag.getIntOr("ResearchStage", 0) : null;
        int width = tag.contains("GridWidth")
                ? tag.getIntOr("GridWidth", 0)
                : Math.min(ThEArcanePattern.MAX_GRID, grid.size());
        int height = tag.contains("GridHeight") ? tag.getIntOr("GridHeight", 0) : 1;

        List<TagKey<Item>> cellTags = new ArrayList<>(ThEArcanePattern.MAX_GRID);
        ListTag tagTag = tag.getListOrEmpty("CellTags");
        for (int cell = 0; cell < ThEArcanePattern.MAX_GRID; cell++) {
            Identifier id =
                    cell < tagTag.size() ? Identifier.tryParse(tagTag.getStringOr(cell, "")) : null;
            cellTags.add(id == null ? null : TagKey.create(Registries.ITEM, id));
        }

        return new ThEArcanePattern(
                output,
                grid,
                List.of(),
                Math.clamp(width, 1, ThEArcanePattern.MAX_GRID),
                Math.clamp(height, 1, ThEArcanePattern.MAX_GRID),
                crystals,
                tag.getIntOr("BaseVis", 0),
                research,
                stage,
                tag.getBooleanOr("NegateResearch", false),
                cellTags,
                // 旧核心没有这个字段，那几个样板一直是展开标签的。
                tag.getBooleanOr("Substitution", true));
    }
}
