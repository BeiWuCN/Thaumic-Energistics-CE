package com.beiwu.thaumicenergistics_ce.blockentity.occultmonitor;

import com.beiwu.thaumicenergistics_ce.compat.thaumaturge.InfusionPreparation.IngredientIcon;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import com.beiwu.thaumicenergistics_ce.blockentity.occultmonitor.BlockEntityOccultMonitor.EssentiaLine;
import com.beiwu.thaumicenergistics_ce.recipe.infusion.InfusionRisk;

final class OccultMonitorReadings {

    private final BlockEntityOccultMonitor monitor;
    private final AltarSurvey survey;
    private final EssentiaReach reach;

    private final OccultMonitorSync bubble = new OccultMonitorSync();

    OccultMonitorReadings(BlockEntityOccultMonitor monitor, AltarSurvey survey, EssentiaReach reach) {
        this.monitor = monitor;
        this.survey = survey;
        this.reach = reach;
    }

    void sync(boolean reportable, InfusionRisk risk) {
        float stability = reportable ? risk.stability()
                : monitor.hasBook() && monitor.getMainNode().isActive() ? survey.idleStability() : Float.NaN;
        bubble.offer(monitor, new OccultMonitorSync.Snapshot(
                reportable,
                reportable ? risk.recipeTier() : InfusionRisk.liveRiskTier(stability),
                risk.instability(),
                Math.round(stability * 10.0F), Float.isNaN(stability) ? 0 : InfusionRisk.stabilityTier(stability),
                survey.report().crafting(),
                survey.craftDisplay(), survey.centerIcon(),
                reach.lines(), survey.preparationLines(), survey.ingredientIcons()));
    }

    List<IngredientIcon> ingredients() {
        return bubble.ingredients();
    }

    List<net.minecraft.network.chat.Component> preparation() {
        return bubble.preparation();
    }

    boolean reporting() {
        return bubble.reporting();
    }

    int tier() {
        return bubble.tier();
    }

    int instability() {
        return bubble.instability();
    }

    int stabilityTier() {
        return bubble.stabilityTier();
    }

    int stabilityTimesTen() {
        return bubble.stabilityTimesTen();
    }

    String stability() {
        return String.format("%.1f", bubble.stabilityTimesTen() / 10.0F);
    }

    boolean crafting() {
        return bubble.crafting();
    }

    IngredientIcon center() {
        return bubble.center();
    }

    ItemStack craft() {
        return bubble.craft();
    }

    List<EssentiaLine> essentia() {
        return bubble.essentia();
    }

    void write(ValueOutput output) {
        bubble.write(output);
    }

    void apply(ValueInput input) {

        bubble.read(input);
    }
}
