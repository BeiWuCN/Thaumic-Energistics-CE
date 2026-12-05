package com.beiwu.thaumicenergistics_ce.blockentity.alchemyprovider;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaConduit;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergistics_ce.registry.capability.CachedEssentiaNeighbours;

/**
 * 主动索取源质的邻居，管道、Thaumatorium、熔炉，跟接收插入的容器相对。
 * 这类机器不提供存储面，容器路径看不到它：
 * 放在 Thaumatorium 旁的供应器会拒掉每一份源质却不报错。源质靠交付到达这种机器，不走插入。
 */
final class SuctionTarget {

    private final IEssentiaConduit transport;

    /** 机器自己的面：在它北边的所有者对应它的 [SOUTH] 面。 */
    private final Direction face;

    private SuctionTarget(IEssentiaConduit transport, Direction face) {
        this.transport = transport;
        this.face = face;
    }

    /** 所有者这一侧的机器；该邻居不从它取东西时是 null。 */
    static @Nullable SuctionTarget on(CachedEssentiaNeighbours neighbours, Direction side) {
        IEssentiaConduit transport = neighbours.conduit(side);
        if (transport == null) {
            return null;
        }
        Direction face = side.getOpposite();
        return transport.connectsOn(face) && transport.receivesOn(face) ? new SuctionTarget(transport, face) : null;
    }

    /** 机器索取的要素；机器没活干时是 null。 */
    @Nullable Holder<IAspect> wants() {
        var pull = transport.pull(face);
        return pull.isActive() ? pull.aspect() : null;
    }

    /** 交付源质：机器留下当前工作要的量，多出来的拒收。 */
    int roomFor(Holder<IAspect> aspect, int limit) {
        int room = transport.roomFor(aspect, face);
        // 没实现容量上限的设备报 MAX_VALUE，那种答复当不了差额：按一次一个慢慢送，
        // 否则会把上限整批灌进去，又回到「预取过量、余量滞留」的老毛病。
        if (room >= Integer.MAX_VALUE) {
            return 1;
        }
        return Math.clamp(room, 0, limit);
    }

    int accept(Holder<IAspect> aspect, int amount) {
        return Math.clamp(transport.insert(aspect, amount, face, false), 0, amount);
    }
}
