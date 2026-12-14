package com.beiwu.thaumicenergistics_ce.blockentity.occultmonitor;

import com.leclowndu93150.thaumaturge.api.aspect.AspectCapabilities;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspectSource;
import appeng.api.storage.MEStorage;
import com.beiwu.thaumicenergistics_ce.blockentity.BlockEntityInfusionProvider;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergistics_ce.blockentity.occultmonitor.BlockEntityOccultMonitor.EssentiaLine;

/**
 * 房间能不能为仪式付账：祭坛周围的容器，以及每个仪式要素的进展。
 * 可用量问 [IAspectSource.amountOf]，它会把我们的供应器算进去。
 * 容器列表带缓存，空结果也缓存：「范围内什么都没有」是常见情况。
 */
final class EssentiaReach {

    /** 祭坛周围的搜索半径 12，等于 {@code EssentiaSources} 自己的容器范围。 */
    private static final int SOURCE_RANGE = 12;

    private final BlockEntityOccultMonitor monitor;

    /** 祭坛周围找到的容器，以及最后一次查找它们的时间。见 {@link #shortOf}。 */
    private final List<BlockPos> sourceCache = new ArrayList<>();
    private long nextSourceScan;
    private @Nullable BlockPos sourceMatrix;

    private final List<EssentiaLine> essentia = new ArrayList<>();

    EssentiaReach(BlockEntityOccultMonitor monitor) {
        this.monitor = monitor;
    }

    /** 祭坛是否够不到仪式仍然需要的要素，问 {@code IAspectSource.amountOf}；
     * 数 {@code getAspects} 会漏掉我们的供应器。 */
    List<EssentiaLine> available(BlockPos matrixPos, @Nullable AspectList remaining) {
        Level level = monitor.getLevel();
        if (remaining == null || remaining.isEmpty() || level == null) {
            return List.of();
        }
        // 在这里解析一次，不按（要素，来源）逐个解析：[amountOf] 会遍历 ME 网络。
        List<IAspectSource> sources = new ArrayList<>(sourcesAround(matrixPos).size());
        List<BlockEntityInfusionProvider> providers = new ArrayList<>();
        for (BlockPos sourcePos : sourcesAround(matrixPos)) {
            if (level.hasChunkAt(sourcePos) && level.getCapability(AspectCapabilities.CONTAINER, sourcePos, null)
                    instanceof IAspectSource source
                    && !source.isBlocked()) {
                if (source instanceof BlockEntityInfusionProvider provider) providers.add(provider);
                else sources.add(source);
            }
        }
        List<EssentiaLine> available = new ArrayList<>();
        for (AspectInstance entry : remaining.entries()) {
            if (entry.amount() <= 0) {
                continue;
            }
            long reachable = 0;
            for (var source : sources) {
                reachable += Math.max(0, source.amountOf(entry.aspect()));
                if (reachable >= entry.amount()) break;
            }
            if (reachable < entry.amount()) {
                var networkAmounts = new IdentityHashMap<MEStorage, Integer>();
                for (var provider : providers) {
                    var storage = provider.networkStorage();
                    if (storage == null) continue;
                    int amount = Math.max(0, provider.amountOf(entry.aspect()));
                    int previous = networkAmounts.getOrDefault(storage, 0);
                    if (amount > previous) {
                        networkAmounts.put(storage, amount);
                        reachable += amount - previous;
                    }
                    if (reachable >= entry.amount()) break;
                }
            }
            long reachableAmount = reachable;
            entry.aspect().unwrapKey().ifPresent(key -> available.add(new EssentiaLine(
                    key.location().toString(), (int) Math.min(reachableAmount, entry.amount()), entry.amount())));
        }
        return available;
    }

    /** 祭坛触及范围内的容器，最多每秒重扫一次。 */
    private List<BlockPos> sourcesAround(BlockPos matrixPos) {
        Level level = monitor.getLevel();
        if (level == null) {
            return List.of();
        }
        long now = level.getGameTime();
        // 空结果也缓存：「范围内没有容器」是常见情况。
        if (matrixPos.equals(sourceMatrix) && now < nextSourceScan) {
            return sourceCache;
        }
        sourceMatrix = matrixPos.immutable();
        nextSourceScan = now + 20;
        sourceCache.clear();
        for (BlockPos pos : BlockPos.betweenClosed(
                matrixPos.offset(-SOURCE_RANGE, -SOURCE_RANGE, -SOURCE_RANGE),
                matrixPos.offset(SOURCE_RANGE, SOURCE_RANGE, SOURCE_RANGE))) {
            if (level.hasChunkAt(pos) && level.getCapability(AspectCapabilities.CONTAINER, pos, null) != null) {
                sourceCache.add(pos.immutable());
            }
        }
        return sourceCache;
    }

    /** 每个仪式要素进展到哪一步：两个数字都取自任务本身，不取自房间扫描
     * （扫描会随仪式进行被抽干）。未知配方报 0 / n。 */
    boolean read(BlockPos matrix, @Nullable AspectList remaining, @Nullable AspectList totalCost) {
        var missing = new java.util.HashMap<String, Integer>();
        for (var line : available(matrix, remaining)) {
            if (line.drawn() < line.total()) missing.put(line.aspect(), line.total() - line.drawn());
        }
        essentia.clear();
        AspectList total = totalCost == null || totalCost.isEmpty() ? remaining : totalCost;
        if (total == null || total.isEmpty()) {
            return false;
        }
        for (AspectInstance entry : total.entries()) {
            if (entry.amount() <= 0) {
                continue;
            }
            int wanted = entry.amount();
            int left = remaining == null ? 0 : remaining.amountOf(entry.aspect());
            ResourceLocation id = entry.aspect().unwrapKey().map(key -> key.location()).orElse(null);
            if (id != null) {
                // 用完整 id 不用路径：客户端解析要素时要看命名空间。
                essentia.add(new EssentiaLine(id.toString(), Math.max(0, wanted - left), wanted,
                        missing.getOrDefault(id.toString(), 0)));
            }
        }
        return !missing.isEmpty();
    }

    void readAvailable(BlockPos matrix, AspectList cost) {
        essentia.clear();
        essentia.addAll(available(matrix, cost));
    }

    void invalidateSources() {
        sourceMatrix = null;
    }

    List<EssentiaLine> lines() {
        return essentia;
    }

    void clear() {
        essentia.clear();
    }
}
