package com.beiwu.thaumicenergisticsce.integration.ae2.bus;

import appeng.api.config.Actionable;
import appeng.api.networking.IGridNode;
import appeng.api.networking.security.IActionSource;
import appeng.api.storage.MEStorage;
import com.beiwu.thaumicenergisticsce.integration.ae2.AEssentiaKey;
import com.beiwu.thaumicenergisticsce.part.EssentiaNeighbour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/**
 * AE2 的合成 CPU 只在货物通过网络 insert 进来时扣减等待量；挂在存储总线后面的罐子只算「存量可见」，
 * 机器把源质直接推进罐子时合成任务会一直等下去。这里在总线 tick 时把正被等待的源质先抽出来、
 * 再插回网络——插入会先命中优先级最高的 CPU 库存，任务因此能继续。
 */
public final class EssentiaCraftPull {
    private EssentiaCraftPull() {}

    public static void pull(ServerLevel level, BlockPos target, Direction face, IGridNode node, MEStorage busInventory, EssentiaBusBuffer recovery) {
        if (!recovery.isEmpty()) return;
        var grid = node.getGrid();
        if (!node.isActive() || grid == null) {
            return;
        }
        var storage = EssentiaNeighbour.find(level, target, face);
        if (storage == null) {
            return;
        }
        var crafting = grid.getCraftingService();
        var network = grid.getStorageService().getInventory();
        var source = IActionSource.empty();
        boolean moved = false;
        for (var entry : storage.contents().sortedByAmount()) {
            var key = AEssentiaKey.of(entry.aspect());
            if (key == null) {
                continue;
            }
            long wanted = Math.min(crafting.getRequestedAmount(key), entry.amount());
            if (wanted > 0) {
                wanted = busInventory.extract(key, wanted, Actionable.SIMULATE, source);
            }
            if (wanted <= 0) {
                continue;
            }
            int pulled = storage.extract(entry.aspect(), (int) Math.min(Integer.MAX_VALUE, wanted), false);
            if (pulled <= 0) {
                continue;
            }
            long stored = network.insert(key, pulled, Actionable.MODULATE, source);
            long left = pulled - stored;
            if (left > 0) {
                long restored = storage.insert(entry.aspect(), (int) left, false);
                if (restored < left) {
                    recovery.store(key, left - restored);
                    grid.getTickManager().alertDevice(node);
                    return;
                }
            }
            moved = true;
        }
        if (moved) {
            grid.getTickManager().alertDevice(node);
        }
    }
}
