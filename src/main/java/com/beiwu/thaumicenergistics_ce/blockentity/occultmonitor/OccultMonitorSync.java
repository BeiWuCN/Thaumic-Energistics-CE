package com.beiwu.thaumicenergistics_ce.blockentity.occultmonitor;

import com.beiwu.thaumicenergistics_ce.compat.thaumaturge.InfusionPreparation.IngredientIcon;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.beiwu.thaumicenergistics_ce.blockentity.ClientSyncSend;
import com.beiwu.thaumicenergistics_ce.recipe.infusion.InfusionRisk;

final class OccultMonitorSync {

    static final String TAG_REPORTING = "Reporting";
    static final String TAG_TIER = "BubbleTier";
    static final String TAG_INSTABILITY = "BubbleInstability";
    static final String TAG_STABILITY = "BubbleStability";
    static final String TAG_CRAFTING = "BubbleCrafting";
    static final String TAG_CRAFT = "BubbleCraft";
    static final String TAG_ESSENTIA = "BubbleEssentia";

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

    void offer(BlockEntity owner, Snapshot reading) {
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

    void write(ValueOutput output) {
        output.store(TAG_INGREDIENTS, INGREDIENT_CODEC, ingredients);
        output.store(TAG_PREPARATION, PREPARATION_CODEC, preparation);
        output.putBoolean(TAG_REPORTING, reporting);
        output.putInt(TAG_TIER, tier);
        output.putInt(TAG_INSTABILITY, instability);
        output.putInt(TAG_STABILITY, stabilityTimesTen);
        output.putInt(TAG_STABILITY_TIER, stabilityTier);
        output.putBoolean(TAG_CRAFTING, crafting);
        output.store(TAG_CENTER, IngredientIcon.CODEC, center);
        output.store(TAG_CRAFT, ItemStack.OPTIONAL_CODEC, craft);
        ValueOutput.ValueOutputList lines = output.childrenList(TAG_ESSENTIA);
        for (BlockEntityOccultMonitor.EssentiaLine line : essentia) {
            ValueOutput entry = lines.addChild();
            entry.putString(TAG_ASPECT, line.aspect());
            entry.putInt(TAG_DRAWN, line.drawn());
            entry.putInt(TAG_TOTAL, line.total());
            entry.putInt(TAG_MISSING, line.missing());
        }
    }

    void read(ValueInput input) {
        ingredients = input.read(TAG_INGREDIENTS, INGREDIENT_CODEC).orElse(List.of());
        preparation = input.read(TAG_PREPARATION, PREPARATION_CODEC).orElse(List.of());
        reporting = input.getBooleanOr(TAG_REPORTING, false);
        tier = Math.max(1, Math.min(InfusionRisk.MAX_RECIPE_TIER, input.getIntOr(TAG_TIER, 0)));
        instability = input.getIntOr(TAG_INSTABILITY, 0);
        stabilityTimesTen = input.getIntOr(TAG_STABILITY, 0);
        stabilityTier = input.getIntOr(TAG_STABILITY_TIER, reporting ? InfusionRisk.stabilityTier(stabilityTimesTen / 10.0F) : 0);
        crafting = input.getBooleanOr(TAG_CRAFTING, false);
        center = input.read(TAG_CENTER, IngredientIcon.CODEC).orElse(IngredientIcon.EMPTY);
        craft = input.read(TAG_CRAFT, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        essentia.clear();
        for (ValueInput entry : input.childrenListOrEmpty(TAG_ESSENTIA)) {
            essentia.add(new BlockEntityOccultMonitor.EssentiaLine(
                    entry.getStringOr(TAG_ASPECT, ""), entry.getIntOr(TAG_DRAWN, 0), entry.getIntOr(TAG_TOTAL, 0), entry.getIntOr(TAG_MISSING, 0)));
        }
    }
}
