package com.beiwu.thaumicenergistics_ce.blockentity.occultmonitor;

import com.beiwu.thaumicenergistics_ce.compat.thaumaturge.InfusionPreparation.IngredientIcon;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import com.beiwu.thaumicenergistics_ce.blockentity.occultmonitor.BlockEntityOccultMonitor.EssentiaLine;
import com.beiwu.thaumicenergistics_ce.recipe.infusion.InfusionRisk;
import com.beiwu.thaumicenergistics_ce.util.ThELog;

/**
 * 气泡的读取面：监控器最后一次发给客户端的内容，以及发送它的快照。
 * 这里只被读，从不计算，玩家看到的气泡就是服务端的快照。
 * 书不在其中，它作为方块状态传输。
 */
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

    /** 把当前读数交给同步单元；它只在有变化时才发。 */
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

    void write(CompoundTag tag, HolderLookup.Provider registries) {
        bubble.write(tag, registries);
    }

    void apply(CompoundTag tag, HolderLookup.Provider registries) {
        if (OccultMonitorTrace.TRACE && monitor.getLevel() != null && monitor.getLevel().isClientSide()) {
            ThELog.LOG.info(
                    "[bubble] tag at {} reporting={} tier={} instability={}",
                    monitor.getBlockPos(), tag.getBoolean(OccultMonitorSync.TAG_REPORTING),
                    tag.getInt(OccultMonitorSync.TAG_TIER),
                    tag.getInt(OccultMonitorSync.TAG_INSTABILITY));
        }
        bubble.read(tag, registries);
    }
}
