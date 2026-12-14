package com.beiwu.thaumicenergistics_ce.blockentity.occultmonitor;

import com.leclowndu93150.thaumaturge.api.infusion.InfusionCraftedEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import com.beiwu.thaumicenergistics_ce.ThEIds;

/**
 * 完成的仪式对看着它的机器做什么：各给一次红石脉冲。Thaumaturge 从 [finishCraft]
 * 在游戏总线上宣告完成，绝不从 [failCraft]：失败的仪式什么都不触发，脉冲的含义才守得住；
 * 只有已在看那座祭坛的机器会响应，它们靠扫描祭坛找出。
 */
@EventBusSubscriber(modid = ThEIds.MODID)
public final class OccultMonitorCraftPulse {

    static final int MONITOR_RADIUS = 12;

    private OccultMonitorCraftPulse() {}

    static boolean inRange(BlockPos monitor, BlockPos matrix) {
        return monitor.distSqr(matrix) <= MONITOR_RADIUS * MONITOR_RADIUS;
    }

    @SubscribeEvent
    public static void onCrafted(InfusionCraftedEvent event) {
        com.beiwu.thaumicenergistics_ce.compat.thaumaturge.TcGolem.completed(event);
        ServerLevel level = event.getLevel();
        BlockPos matrix = event.getMatrixPos();
        for (var monitor : watchers(level, matrix, false)) {
            if (monitor.watches(matrix)) monitor.startPulse();
            monitor.finishWatching();
        }
    }

    public static boolean inspectAttempt(ServerLevel level, BlockPos matrix, boolean failed) {
        boolean shortages = false;
        for (var monitor : watchers(level, matrix, false)) {
            if (monitor.watches(matrix)) shortages |= monitor.inspectAttempt(level, failed);
        }
        return shortages;
    }

    public static void onWandClick(ServerLevel level, BlockPos matrix) {
        for (var monitor : watchers(level, matrix, true)) {
            monitor.inspectAttempt(level, false);
        }
    }

    private static List<BlockEntityOccultMonitor> watchers(ServerLevel level, BlockPos matrix, boolean start) {
        return nearby(level, matrix, BlockEntityOccultMonitor.class).stream()
                .filter(monitor -> start ? monitor.beginWatching(matrix) : monitor.tracks(matrix))
                .toList();
    }

    static <T extends BlockEntity> List<T> nearby(ServerLevel level, BlockPos center, Class<T> type) {
        var result = new ArrayList<T>();
        int minChunkX = (center.getX() - MONITOR_RADIUS) >> 4;
        int maxChunkX = (center.getX() + MONITOR_RADIUS) >> 4;
        int minChunkZ = (center.getZ() - MONITOR_RADIUS) >> 4;
        int maxChunkZ = (center.getZ() + MONITOR_RADIUS) >> 4;
        for (int x = minChunkX; x <= maxChunkX; x++) {
            for (int z = minChunkZ; z <= maxChunkZ; z++) {
                var chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (var entity : chunk.getBlockEntities().values()) {
                    if (type.isInstance(entity) && !entity.isRemoved() && inRange(entity.getBlockPos(), center)) {
                        result.add(type.cast(entity));
                    }
                }
            }
        }
        return result;
    }
}
