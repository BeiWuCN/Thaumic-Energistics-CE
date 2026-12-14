package com.beiwu.thaumicenergistics_ce.blockentity.occultmonitor;

import com.beiwu.thaumicenergistics_ce.compat.thaumaturge.InfusionPreparation.IngredientIcon;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.beiwu.thaumicenergistics_ce.blockentity.ClientSyncSend;
import com.beiwu.thaumicenergistics_ce.recipe.infusion.InfusionRisk;

/** 神秘监控器客户端侧的气泡副本，从 {@link BlockEntityOccultMonitor} 拆出。
 * 渲染器读副本，只在有数据包发出时替换，一次渲染不会看到半个气泡；
 * 祭坛的实时数字与副本比较，决定是否发这个数据包。 */
final class OccultMonitorSync {

    /** 气泡的线上名称。Jade 载荷在自己的契约里写出第一个名字，
     * 即 {@code OccultMonitorProvider.TAG_REPORTING}；两个名字得一致。 */
    static final String TAG_REPORTING = "Reporting";
    static final String TAG_TIER = "BubbleTier";
    static final String TAG_INSTABILITY = "BubbleInstability";
    static final String TAG_STABILITY = "BubbleStability";
    static final String TAG_CRAFTING = "BubbleCrafting";
    static final String TAG_CRAFT = "BubbleCraft";
    static final String TAG_ESSENTIA = "BubbleEssentia";

    /** {@link #TAG_ESSENTIA} 一行之内的三个名称。 */
    private static final String TAG_ASPECT = "Aspect";
    private static final String TAG_DRAWN = "Drawn";
    private static final String TAG_TOTAL = "Total";
    private static final String TAG_MISSING = "Missing";

    private static final String TAG_PREPARATION = "BubblePreparation";
    private static final com.mojang.serialization.Codec<List<Component>> PREPARATION_CODEC =
            ComponentSerialization.CODEC.listOf();
    private static final String TAG_CENTER = "BubbleCenter";
    private static final String TAG_INGREDIENTS = "BubbleIngredients";
    private static final com.mojang.serialization.Codec<List<IngredientIcon>> INGREDIENT_CODEC = IngredientIcon.CODEC.listOf();
    private IngredientIcon center = IngredientIcon.EMPTY;
    private List<IngredientIcon> ingredients = List.of();

    List<IngredientIcon> ingredients() {
        return ingredients;
    }

    private List<Component> preparation = List.of();

    List<Component> preparation() {
        return preparation;
    }

    private boolean reporting;
    private int tier = 1;
    private int instability;
    private static final String TAG_STABILITY_TIER = "BubbleStabilityTier";
    private int stabilityTier;
    private int stabilityTimesTen = 250;
    private boolean crafting;
    private ItemStack craft = ItemStack.EMPTY;
    private final List<BlockEntityOccultMonitor.EssentiaLine> essentia = new ArrayList<>();

    private boolean sentReporting;
    private int sentTier = -1;
    private int sentInstability = -1;
    private String sentSignature = "";

    /** 一次祭坛读数，由监控器交付。 */
    record Snapshot(
            boolean reporting,
            int tier,
            int instability,
            int stabilityTimesTen,
            int stabilityTier,
            boolean crafting,
            ItemStack craft, IngredientIcon center,
            List<BlockEntityOccultMonitor.EssentiaLine> lines, List<Component> preparation, List<IngredientIcon> ingredients) {}

    boolean reporting() {
        return reporting;
    }

    int tier() {
        return tier;
    }

    int instability() {
        return instability;
    }

    int stabilityTier() {
        return stabilityTier;
    }

    int stabilityTimesTen() {
        return stabilityTimesTen;
    }

    boolean crafting() {
        return crafting;
    }

    IngredientIcon center() {
        return center;
    }

    ItemStack craft() {
        return craft;
    }

    List<BlockEntityOccultMonitor.EssentiaLine> essentia() {
        return List.copyOf(essentia);
    }

    /** 收下一次读数，与上次发送的不同才发。 */
    void offer(BlockEntity owner, Snapshot reading) {
        // 合成期间稳定性会变，它算签名的一部分，否则气泡会冻结。
        String signature = reading.crafting() + "|" + reading.craft().getItem() + "|" + reading.lines()
                + "|" + reading.stabilityTimesTen();
        if (reading.reporting() == sentReporting
                && reading.tier() == sentTier
                && reading.instability() == sentInstability
                && reading.stabilityTier() == stabilityTier
                && signature.equals(sentSignature)
                && ItemStack.matches(craft, reading.craft()) && center.equals(reading.center())
                && preparation.equals(reading.preparation()) && ingredients.equals(reading.ingredients())) {
            return;
        }
        sentReporting = reading.reporting();
        sentTier = reading.tier();
        sentInstability = reading.instability();
        sentSignature = signature;
        reporting = reading.reporting();
        tier = reading.tier();
        instability = reading.instability();
        stabilityTimesTen = reading.stabilityTimesTen();
        stabilityTier = reading.stabilityTier();
        crafting = reading.crafting();
        craft = reading.craft();
        center = reading.center();
        preparation = reading.preparation();
        ingredients = reading.ingredients();
        essentia.clear();
        essentia.addAll(reading.lines());
        ClientSyncSend.sendBlockEntityUpdate(owner);
    }

    /** 写更新标签里气泡的那一半。书不在这里，它作为方块状态传输。 */
    void write(CompoundTag tag, HolderLookup.Provider registries) {
        INGREDIENT_CODEC.encodeStart(registries.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), ingredients)
                .result().ifPresent(encoded -> tag.put(TAG_INGREDIENTS, encoded));
        PREPARATION_CODEC.encodeStart(registries.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), preparation)
                .result().ifPresent(encoded -> tag.put(TAG_PREPARATION, encoded));
        tag.putBoolean(TAG_REPORTING, reporting);
        tag.putInt(TAG_TIER, tier);
        tag.putInt(TAG_INSTABILITY, instability);
        tag.putInt(TAG_STABILITY, stabilityTimesTen);
        tag.putInt(TAG_STABILITY_TIER, stabilityTier);
        tag.putBoolean(TAG_CRAFTING, crafting);
        IngredientIcon.CODEC.encodeStart(registries.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), center)
                .result().ifPresent(encoded -> tag.put(TAG_CENTER, encoded));
        tag.put(TAG_CRAFT, craft.saveOptional(registries));
        ListTag lines = new ListTag();
        for (BlockEntityOccultMonitor.EssentiaLine line : essentia) {
            CompoundTag entry = new CompoundTag();
            entry.putString(TAG_ASPECT, line.aspect());
            entry.putInt(TAG_DRAWN, line.drawn());
            entry.putInt(TAG_TOTAL, line.total());
            entry.putInt(TAG_MISSING, line.missing());
            lines.add(entry);
        }
        tag.put(TAG_ESSENTIA, lines);
    }

    /** 把更新标签里气泡的那一半读回渲染器画的副本。 */
    void read(CompoundTag tag, HolderLookup.Provider registries) {
        ingredients = tag.contains(TAG_INGREDIENTS) ? INGREDIENT_CODEC
                .parse(registries.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), tag.get(TAG_INGREDIENTS))
                .result().orElse(List.of()) : List.of();
        preparation = tag.contains(TAG_PREPARATION) ? PREPARATION_CODEC
                .parse(registries.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), tag.get(TAG_PREPARATION))
                .result().orElse(List.of()) : List.of();
        reporting = tag.getBoolean(TAG_REPORTING);
        tier = Math.max(1, Math.min(InfusionRisk.MAX_RECIPE_TIER, tag.getInt(TAG_TIER)));
        instability = tag.getInt(TAG_INSTABILITY);
        stabilityTimesTen = tag.getInt(TAG_STABILITY);
        stabilityTier = tag.contains(TAG_STABILITY_TIER) ? tag.getInt(TAG_STABILITY_TIER)
                : reporting ? InfusionRisk.stabilityTier(stabilityTimesTen / 10.0F) : 0;
        crafting = tag.getBoolean(TAG_CRAFTING);
        center = tag.contains(TAG_CENTER) ? IngredientIcon.CODEC
                .parse(registries.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), tag.get(TAG_CENTER))
                .result().orElse(IngredientIcon.EMPTY) : IngredientIcon.EMPTY;
        craft = ItemStack.parseOptional(registries, tag.getCompound(TAG_CRAFT));
        essentia.clear();
        ListTag lines = tag.getList(TAG_ESSENTIA, Tag.TAG_COMPOUND);
        for (int i = 0; i < lines.size(); i++) {
            CompoundTag entry = lines.getCompound(i);
            essentia.add(new BlockEntityOccultMonitor.EssentiaLine(
                    entry.getString(TAG_ASPECT), entry.getInt(TAG_DRAWN), entry.getInt(TAG_TOTAL), entry.getInt(TAG_MISSING)));
        }
    }
}
