package com.beiwu.thaumicenergistics_ce.blockentity.occultmonitor;

import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.content.infusion.BlockEntityInfusionMatrix;
import java.util.Comparator;
import com.beiwu.thaumicenergistics_ce.compat.thaumaturge.InfusionPreparation;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergistics_ce.blockentity.occultmonitor.BlockEntityOccultMonitor.Report;
import com.beiwu.thaumicenergistics_ce.compat.thaumaturge.TcInfusion;
import com.beiwu.thaumicenergistics_ce.compat.thaumaturge.TcInfusion.Altar;
import com.beiwu.thaumicenergistics_ce.recipe.infusion.InfusionRisk;

/**
 * 找到监控器盯着的祭坛并读它：房间对称性、仪式不稳定度、仪式要吃的触媒。
 * 找到过的原地复查；空搜索退避，一个立方体是 15,625 次查找。
 * 勘察说的是房间，不是仪式，仪式之间也照跑。
 */
final class AltarSurvey {

    /** 祭坛能站多远。{@code OccultMonitorCraftPulse} 扫同一个立方体，两个距离不能漂开。 */


    private static final int SURVEY_INTERVAL = 40;

    private static final int RECIPE_CACHE_TICKS = BlockEntityOccultMonitor.SCAN_INTERVAL;

    private final BlockEntityOccultMonitor monitor;
    private final EssentiaReach reach;

    private @Nullable BlockPos matrixPos;
    private @Nullable BlockPos idleMatrixPos;
    private long nextIdleSearch;


    private long nextSurvey;

    /** 下次搜索前等多久；每空一次翻倍，新祭坛一秒内也能找到。 */

    private List<BlockPos> surveyedProblems = List.of();
    /** {@link #surveyedProblems} 读自哪个祭坛。 */
    private @Nullable BlockPos surveyedAt;

    private @Nullable BlockPos cachedRecipePos;
    private InfusionPreparation preparation = InfusionPreparation.EMPTY;
    private long failureUntil;
    private long cachedRecipeAt;

    private Report report = Report.NONE;

    /** 节点上次活跃后搜过没有。“没有祭坛”只有搜过后才算事实。
     * 不落盘：重载的世界就是没搜过。 */
    private boolean altarSearched;

    private InfusionRisk risk = InfusionRisk.NONE;

    private ItemStack craftDisplay = ItemStack.EMPTY;

    AltarSurvey(BlockEntityOccultMonitor monitor, EssentiaReach reach) {
        this.monitor = monitor;
        this.reach = reach;
    }

    /** 更新玩家已选中的祭坛。 */
    void scan() {
        Level level = monitor.getLevel();
        if (level == null || matrixPos == null) return;
        if (!OccultMonitorCraftPulse.inRange(monitor.getBlockPos(), matrixPos)) {
            stopWatching();
            monitor.setChanged();
            return;
        }
        if (!level.hasChunkAt(matrixPos)) return;
        Altar altar = TcInfusion.altarAt(level, matrixPos);
        if (altar == null || report.crafting() && !altar.crafting()) {
            stopWatching();
            monitor.setChanged();
            return;
        }
        altarSearched = true;
        report = read(altar, matrixPos);
    }

    float idleStability() {
        if (!(monitor.getLevel() instanceof ServerLevel level)) return Float.NaN;
        BlockPos center = monitor.getBlockPos();
        long now = level.getGameTime();
        if (now >= nextIdleSearch) {
            nextIdleSearch = now + SURVEY_INTERVAL;
            idleMatrixPos = OccultMonitorCraftPulse.nearby(level, center, TcInfusion.matrixType()).stream()
                    .map(BlockEntityInfusionMatrix::getBlockPos)
                    .min(Comparator.comparingDouble((BlockPos pos) -> pos.distSqr(center)).thenComparing(Comparator.naturalOrder()))
                    .orElse(null);
        }
        if (idleMatrixPos == null) return Float.NaN;
        var chunk = level.getChunkSource().getChunkNow(idleMatrixPos.getX() >> 4, idleMatrixPos.getZ() >> 4);
        if (chunk != null && chunk.getBlockEntities().get(idleMatrixPos) instanceof BlockEntityInfusionMatrix matrix
                && !matrix.isRemoved()) {
            return matrix.stability();
        }
        idleMatrixPos = null;
        nextIdleSearch = now;
        return Float.NaN;
    }

    void stopWatching() {
        matrixPos = null;
        failureUntil = 0;
        forget();
    }

    private Report read(Altar altar, BlockPos pos) {
        boolean crafting = altar.crafting();
        float stability = altar.stability();
        AspectList remaining = altar.remaining();

        // 勘察说的是房间，不是仪式：每两秒一次，遇到新祭坛马上做。
        Level level = monitor.getLevel();
        if (level != null) {
            long now = level.getGameTime();
            if (now >= nextSurvey || !pos.equals(surveyedAt)) {
                nextSurvey = now + SURVEY_INTERVAL;
                surveyedAt = pos.immutable();
                List<BlockPos> problems = TcInfusion.problemBlocks(level, pos);
                if (problems != null) {
                    surveyedProblems = problems;
                }
            }
        }
        List<BlockPos> problems = surveyedProblems;
        // 短缺指祭坛找不到的源质，不是它还没耗掉的源质。
        craftDisplay = altar.result();
        int instability = altar.instability() == null ? 0 : altar.instability();
        boolean shortages = false;
        if (crafting) {
            failureUntil = 0;
            shortages = reach.read(pos, remaining, altar.totalCost());
        } else if (level instanceof ServerLevel server) {
            long now = server.getGameTime();
            if (!pos.equals(cachedRecipePos) || now - cachedRecipeAt >= RECIPE_CACHE_TICKS) {
                cachedRecipePos = pos.immutable();
                cachedRecipeAt = now;
                preparation = TcInfusion.preparation(server, pos);
            }
            craftDisplay = preparation.result();
            instability = preparation.instability();
            reach.readAvailable(pos, preparation.cost());
            shortages = reach.lines().stream().anyMatch(line -> line.drawn() < line.total());
        }
        risk = new InfusionRisk(instability, problems.size(), shortages, stability);
        return new Report(true, crafting, stability, remaining, problems);
    }

    boolean refreshAttempt(ServerLevel level, boolean failed) {
        cachedRecipePos = null;
        reach.invalidateSources();
        if (failed) {
            failureUntil = level.getGameTime() + 60;
        }
        scan();
        return report.foundAltar() && preparation.exact()
                && reach.lines().stream().anyMatch(line -> line.drawn() < line.total());
    }

    InfusionPreparation.IngredientIcon centerIcon() {
        if (!report.foundAltar()) return InfusionPreparation.IngredientIcon.EMPTY;
        if (!report.crafting()) return preparation.center();
        Level level = monitor.getLevel();
        return level == null || matrixPos == null ? InfusionPreparation.IngredientIcon.EMPTY
                : new InfusionPreparation.IngredientIcon(TcInfusion.centerIngredient(level, matrixPos), true);
    }

    List<InfusionPreparation.IngredientIcon> ingredientIcons() {
        if (!report.foundAltar()) return List.of();
        if (report.crafting() && matrixPos != null && monitor.getLevel() instanceof ServerLevel level) {
            return TcInfusion.runningIngredients(level, matrixPos);
        }
        return preparation.icons();
    }

    List<Component> preparationLines() {
        if (!report.foundAltar() || report.crafting()) {
            return List.of();
        }
        if (monitor.getLevel() != null && monitor.getLevel().getGameTime() < failureUntil
                && (preparation == InfusionPreparation.EMPTY || preparation.exact())
                && reach.lines().stream().noneMatch(line -> line.drawn() < line.total())) {
            var lines = new java.util.ArrayList<>(preparation.lines());
            lines.add(Component.translatable("thaumicenergistics_ce.monitor.bubble."
                    + (preparation == InfusionPreparation.EMPTY ? "missing_catalyst" : "cannot_start"))
                    .withStyle(ChatFormatting.RED));
            return List.copyOf(lines);
        }
        return preparation.lines();
    }
    Report report() {
        return report;
    }

    InfusionRisk risk() {
        return risk;
    }

    boolean searched() {
        return altarSearched;
    }

    ItemStack craftDisplay() {
        return craftDisplay;
    }

    @Nullable BlockPos matrixPos() {
        return matrixPos;
    }

    void setMatrixPos(@Nullable BlockPos matrixPos) {
        this.matrixPos = matrixPos;
    }

    /** 节点离线：没搜过，上一次读数丢掉，不当成当前读数报出去。
     * 风险留着，那是房间的风险，不是网格的。 */
    void forget() {
        altarSearched = false;
        report = Report.NONE;
        preparation = InfusionPreparation.EMPTY;
        reach.clear();
        craftDisplay = ItemStack.EMPTY;
        cachedRecipePos = null;
    }
}
