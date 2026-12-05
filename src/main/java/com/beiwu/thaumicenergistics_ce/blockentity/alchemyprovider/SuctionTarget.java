package com.beiwu.thaumicenergistics_ce.blockentity.alchemyprovider;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaTransport;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergistics_ce.registry.capability.CachedEssentiaNeighbours;

final class SuctionTarget {

    private final IEssentiaTransport transport;

    private final Direction face;

    private SuctionTarget(IEssentiaTransport transport, Direction face) {
        this.transport = transport;
        this.face = face;
    }

    static @Nullable SuctionTarget on(CachedEssentiaNeighbours neighbours, Direction side) {
        IEssentiaTransport transport = neighbours.transport(side);
        if (transport == null) {
            return null;
        }
        Direction face = side.getOpposite();
        return transport.isConnectable(face) && transport.canInputFrom(face) ? new SuctionTarget(transport, face) : null;
    }

    @Nullable Holder<IAspect> wants() {
        return transport.getSuctionAmount(face) <= 0 ? null : transport.getSuctionType(face);
    }

    int roomFor(Holder<IAspect> aspect, int limit) {
        int space = transport.spaceFor(aspect, face);
        // Legacy sinks without a space query can reject a batch after accepting their last unit.
        return space == Integer.MAX_VALUE ? Math.min(1, limit) : Math.clamp(space, 0, limit);
    }

    int accept(Holder<IAspect> aspect, int amount) {
        return Math.clamp(transport.addEssentia(aspect, amount, face), 0, amount);
    }
}
