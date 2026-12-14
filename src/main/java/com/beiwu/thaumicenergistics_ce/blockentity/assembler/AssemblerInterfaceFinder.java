package com.beiwu.thaumicenergistics_ce.blockentity.assembler;

import appeng.api.parts.IPartHost;
import appeng.util.Platform;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergistics_ce.part.PartVisInterface;

/** 找到最近的活跃 vis 接口并缓存，扫描无果后逐次退避。 */
final class AssemblerInterfaceFinder {

    /** 机器搜本 mod 的 vis 接口搜多远：中继点自身的覆盖范围。 */
    private static final int INTERFACE_RANGE = 8;

    /** 扫描接口无果后等多久。那个立方体是 4,913 次方块实体查找。 */
    private static final int INTERFACE_MISS_MAX = 200;

    private final int pollInterval;

    private List<PartVisInterface> nearbyInterfaces = List.of();
    private long nextInterfaceLookup;

    private int interfaceMissBackoff;

    AssemblerInterfaceFinder(int pollInterval) {
        this.pollInterval = pollInterval;
        this.interfaceMissBackoff = pollInterval;
    }

    List<PartVisInterface> nearby(ServerLevel server, BlockPos machinePos) {
        long now = server.getGameTime();
        if (now >= nextInterfaceLookup) {
            nearbyInterfaces = find(server, machinePos);
            nextInterfaceLookup = now + interfaceMissBackoff;
            interfaceMissBackoff = nearbyInterfaces.isEmpty()
                    ? Math.min(INTERFACE_MISS_MAX, interfaceMissBackoff * 2)
                    : pollInterval;
        }

        PartVisInterface attached = attached(server, machinePos);
        if (attached == null || !attached.isActive()) {
            return nearbyInterfaces;
        }
        List<PartVisInterface> ordered = new ArrayList<>(nearbyInterfaces.size() + 1);
        ordered.add(attached);
        for (PartVisInterface part : nearbyInterfaces) {
            if (part != attached) {
                ordered.add(part);
            }
        }
        return ordered;
    }

    static @Nullable PartVisInterface attached(ServerLevel server, BlockPos machinePos) {
        PartVisInterface inactive = null;
        for (Direction direction : Direction.values()) {
            BlockPos cablePos = machinePos.relative(direction);
            var chunk = server.getChunkSource().getChunkNow(cablePos.getX() >> 4, cablePos.getZ() >> 4);
            if (chunk == null) continue;
            if (chunk.getBlockEntity(cablePos) instanceof IPartHost host
                    && host.getPart(direction.getOpposite()) instanceof PartVisInterface part) {
                if (part.isActive()) return part;
                if (inactive == null) inactive = part;
            }
        }
        return inactive;
    }

    private List<PartVisInterface> find(ServerLevel server, BlockPos machinePos) {
        record Candidate(PartVisInterface part, double distance) {}
        List<Candidate> candidates = new ArrayList<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = -INTERFACE_RANGE; x <= INTERFACE_RANGE; x++) {
            for (int y = -INTERFACE_RANGE; y <= INTERFACE_RANGE; y++) {
                for (int z = -INTERFACE_RANGE; z <= INTERFACE_RANGE; z++) {
                    cursor.setWithOffset(machinePos, x, y, z);
                    if (!server.hasChunkAt(cursor) || !(server.getBlockEntity(cursor) instanceof IPartHost host)) {
                        continue;
                    }
                    for (Direction side : Platform.DIRECTIONS_WITH_NULL) {
                        if (host.getPart(side) instanceof PartVisInterface part && part.isActive()) {
                            candidates.add(new Candidate(part, cursor.distSqr(machinePos)));
                        }
                    }
                }
            }
        }
        candidates.sort(Comparator.comparingDouble(Candidate::distance));
        return candidates.stream().map(Candidate::part).toList();
    }
}
