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
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergistics_ce.blockentity.occultmonitor.BlockEntityOccultMonitor.EssentiaLine;

final class EssentiaReach {

    private static final int SOURCE_RANGE = 12;

    private final BlockEntityOccultMonitor monitor;

    private final List<BlockPos> sourceCache = new ArrayList<>();
    private long nextSourceScan;
    private @Nullable BlockPos sourceMatrix;

    private final List<EssentiaLine> essentia = new ArrayList<>();

    EssentiaReach(BlockEntityOccultMonitor monitor) {
        this.monitor = monitor;
    }

    List<EssentiaLine> available(BlockPos matrixPos, @Nullable AspectList remaining) {
        Level level = monitor.getLevel();
        if (remaining == null || remaining.isEmpty() || level == null) {
            return List.of();
        }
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
                    key.identifier().toString(), (int) Math.min(reachableAmount, entry.amount()), entry.amount())));
        }
        return available;
    }

    private List<BlockPos> sourcesAround(BlockPos matrixPos) {
        Level level = monitor.getLevel();
        if (level == null) {
            return List.of();
        }
        long now = level.getGameTime();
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
            Identifier id = entry.aspect().unwrapKey().map(key -> key.identifier()).orElse(null);
            if (id != null) {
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
