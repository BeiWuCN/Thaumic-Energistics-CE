package com.beiwu.thaumicenergisticsce.blockentity.alchemyprovider;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaStorage;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergisticsce.registry.capability.CachedEssentiaNeighbours;

/**
 * 供应器的缓冲：源质送往外界途中的暂存，一次一个 tick。
 * 重载后继续交付已从网络取出的源质。
 * 没接东西的供应器拒绝一切；机器的抽吸量从网格取。
 * 每次改动递增 revision，容器的缓存只需要这个数。
 */
final class AlchemyProviderBuffer {

    private final BlockEntityAlchemyProvider provider;

    private final Map<Holder<IAspect>, Integer> buffer = new HashMap<>();
    private final Map<Holder<IAspect>, Integer> pendingDelivery = new HashMap<>();

    /** 上一轮真正走通的方向及其源质；只给渲染层看，逻辑不读。 */
    private final Map<Direction, Holder<IAspect>> movedFaces = new EnumMap<>(Direction.class);

    private final CachedEssentiaNeighbours neighbours;

    private long revision;

    AlchemyProviderBuffer(BlockEntityAlchemyProvider provider) {
        this.provider = provider;
        this.neighbours = new CachedEssentiaNeighbours(provider);
    }

    int buffered(Holder<IAspect> aspect) {
        return buffer.getOrDefault(aspect, 0);
    }

    long revision() {
        return revision;
    }

    boolean isEmpty() {
        return buffer.isEmpty();
    }

    boolean hasPendingDelivery() {
        return !pendingDelivery.isEmpty();
    }

    int drainOnRemoval() {
        provider.refundUndelivered(pendingDelivery, Set.of());
        return drain(buffer, provider) + drain(pendingDelivery, null);
    }

    static int drain(Map<Holder<IAspect>, Integer> contents, @Nullable BlockEntityAlchemyProvider target) {
        if (contents.isEmpty()) return 0;
        var held = new HashMap<>(contents);
        contents.clear();
        if (target != null) target.returnBuffered(held);
        return held.values().stream().mapToInt(Integer::intValue).sum();
    }

    AspectList pendingContents() {
        return AspectList.ofEntries(pendingDelivery.entrySet().stream()
                .map(entry -> new AspectInstance(entry.getKey(), entry.getValue())).toList());
    }

    /** 上一轮走通的方向及对应源质，供粒子流取色与定向。 */
    Map<Direction, Holder<IAspect>> lastMovedFaces() {
        return movedFaces;
    }

    void restorePending(AspectList saved) {
        pendingDelivery.clear();
        saved.entries().forEach(entry -> pendingDelivery.put(entry.aspect(), entry.amount()));
    }

    void restore(AspectList saved) {
        buffer.clear();
        saved.entries().forEach(entry -> buffer.put(entry.aspect(), entry.amount()));
        revision++;
    }

    int insert(Holder<IAspect> aspect, int amount, boolean simulate) {
        if (aspect == null || amount <= 0 || !hasAnyTarget()) {
            return 0;
        }
        int held = buffer.getOrDefault(aspect, 0);
        int space = BlockEntityAlchemyProvider.BUFFER_PER_ASPECT - held;
        if (space <= 0) {
            return 0;
        }
        int accepted = Math.min(amount, space);
        if (!simulate) {
            buffer.put(aspect, held + accepted);
            revision++;
            provider.setChanged();
        }
        return accepted;
    }

    AspectList contents() {
        if (buffer.isEmpty()) {
            return AspectList.EMPTY;
        }
        var entries = new ArrayList<AspectInstance>();
        buffer.forEach((aspect, amount) -> {
            if (amount > 0) {
                entries.add(new AspectInstance(aspect, amount));
            }
        });
        return AspectList.ofEntries(entries);
    }

    /** 任一邻接方收源质时为 true；否则插入无处可去。 */
    boolean hasAnyTarget() {
        for (Direction side : Direction.values()) {
            if (neighbours.storage(side) != null || SuctionTarget.on(neighbours, side) != null) {
                return true;
            }
        }
        return false;
    }

    /** 有活干时为 true：有源质等着送出，或有机器在索要。 */
    boolean hasWork() {
        if (!buffer.isEmpty() || hasPendingDelivery()) {
            return true;
        }
        for (Direction side : Direction.values()) {
            SuctionTarget machine = machine(side);
            if (machine != null && machine.wants() != null) {
                return true;
            }
        }
        return false;
    }

    /** 该方向上值得投喂的机器；可插入的容器占着那块位置时为空。 */
    private @Nullable SuctionTarget machine(Direction side) {
        if (neighbours.storage(side) != null) {
            return null;
        }
        return SuctionTarget.on(neighbours, side);
    }

    /** 把缓冲挨个交给各方向的邻接方，返回是否有东西移动。 */
    boolean push() {
        if (provider.getLevel() == null) {
            return false;
        }
        movedFaces.clear();
        boolean movedAnything = false;

        var aspects = new ArrayList<>(buffer.keySet());
        for (Holder<IAspect> aspect : aspects) {
            int remaining = buffer.getOrDefault(aspect, 0);
            if (remaining <= 0) {
                buffer.remove(aspect);
                continue;
            }
            for (Direction side : Direction.values()) {
                if (remaining <= 0) {
                    break;
                }
                int accepted = hand(side, aspect, remaining);
                if (accepted > 0) {
                    remaining -= accepted;
                    movedAnything = true;
                    movedFaces.put(side, aspect);
                }
            }
            if (remaining <= 0) {
                buffer.remove(aspect);
            } else {
                buffer.put(aspect, remaining);
            }
        }

        movedAnything |= fulfillMachineRequests();
        if (movedAnything) {
            revision++;
            provider.setChanged();
        }
        return movedAnything;
    }

    /** 容器只接受一次插入；抽吸机器改成直接交付同样的量。 */
    private int hand(Direction side, Holder<IAspect> aspect, int amount) {
        IEssentiaStorage target = neighbours.storage(side);
        if (target != null) {
            return Math.clamp(target.insert(aspect, amount, false), 0, amount);
        }
        SuctionTarget machine = SuctionTarget.on(neighbours, side);
        return machine == null ? 0 : machine.accept(aspect, amount);
    }

    /**
     * 取抽吸机器要的量：来源是网格，缓冲只是中转点。
     * 旁边没有容器的机器否则会一直等一个永远不来的插入。
     */
    private boolean fulfillMachineRequests() {
        boolean changed = false;
        var requested = new HashSet<Holder<IAspect>>();
        for (Direction side : Direction.values()) {
            SuctionTarget machine = machine(side);
            if (machine == null) {
                continue;
            }
            Holder<IAspect> wanted = machine.wants();
            if (wanted == null) {
                continue;
            }
            requested.add(wanted);
            if (buffered(wanted) > 0) {
                continue;
            }
            int room = machine.roomFor(wanted, BlockEntityAlchemyProvider.MAX_BATCH);
            if (room <= 0) {
                continue;
            }
            int held = pendingDelivery.getOrDefault(wanted, 0);
            int taken = held == 0 ? provider.takeForLink(wanted, room, false) : 0;
            int available = held + taken;
            if (available <= 0) {
                continue;
            }
            int accepted = machine.accept(wanted, Math.min(room, available));
            if (accepted > 0) {
                movedFaces.put(side, wanted);
            }
            int remaining = available - accepted;
            if (remaining > 0) {
                pendingDelivery.put(wanted, remaining);
            } else {
                pendingDelivery.remove(wanted);
            }
            changed |= taken > 0 || accepted > 0;
        }
        return provider.refundUndelivered(pendingDelivery, requested) || changed;
    }
}
