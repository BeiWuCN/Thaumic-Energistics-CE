package com.beiwu.thaumicenergisticsce.blockentity.alchemyprovider;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaStorage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergisticsce.registry.capability.CachedEssentiaNeighbours;
import com.beiwu.thaumicenergisticsce.util.ThETransaction;

final class AlchemyProviderBuffer {

    private final BlockEntityAlchemyProvider provider;

    private final Map<Holder<IAspect>, Integer> buffer = new HashMap<>();
    private final Map<Holder<IAspect>, Integer> pendingDelivery = new HashMap<>();

    private final CachedEssentiaNeighbours neighbours;

    private long revision;

    private final SnapshotJournal<BufferSnapshot> journal = new SnapshotJournal<>() {
        @Override
        protected BufferSnapshot createSnapshot() {
            return new BufferSnapshot(Map.copyOf(buffer), revision);
        }

        @Override
        protected void revertToSnapshot(BufferSnapshot snapshot) {
            buffer.clear();
            buffer.putAll(snapshot.contents());
            revision = snapshot.revision();
        }

        @Override
        protected void onRootCommit(BufferSnapshot original) {
            if (revision != original.revision()) {
                provider.setChanged();
            }
        }
    };

    private record BufferSnapshot(Map<Holder<IAspect>, Integer> contents, long revision) {}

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

    void retainUndelivered(Holder<IAspect> aspect, int amount) {
        pendingDelivery.merge(aspect, amount, Integer::sum);
        provider.setChanged();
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

    void restorePending(AspectList saved) {
        pendingDelivery.clear();
        saved.entries().forEach(entry -> pendingDelivery.put(entry.aspect(), entry.amount()));
    }

    void restore(AspectList saved) {
        buffer.clear();
        saved.entries().forEach(entry -> buffer.put(entry.aspect(), entry.amount()));
        revision++;
    }

    int insert(Holder<IAspect> aspect, int amount, TransactionContext transaction) {
        int accepted = previewInsert(aspect, amount);
        if (accepted <= 0) {
            return 0;
        }
        journal.updateSnapshots(transaction);
        buffer.put(aspect, buffer.getOrDefault(aspect, 0) + accepted);
        revision++;
        return accepted;
    }

    int previewInsert(Holder<IAspect> aspect, int amount) {
        if (aspect == null || amount <= 0 || !hasAnyTarget()) {
            return 0;
        }
        int space = BlockEntityAlchemyProvider.BUFFER_PER_ASPECT - buffer.getOrDefault(aspect, 0);
        return space <= 0 ? 0 : Math.min(amount, space);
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

    boolean hasAnyTarget() {
        for (Direction side : Direction.values()) {
            if (neighbours.storage(side) != null || SuctionTarget.on(neighbours, side) != null) {
                return true;
            }
        }
        return false;
    }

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

    private @Nullable SuctionTarget machine(Direction side) {
        if (neighbours.storage(side) != null) {
            return null;
        }
        return SuctionTarget.on(neighbours, side);
    }

    boolean push() {
        if (provider.getLevel() == null) {
            return false;
        }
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

    private int hand(Direction side, Holder<IAspect> aspect, int amount) {
        IEssentiaStorage target = neighbours.storage(side);
        if (target != null) {
            return Math.clamp(ThETransaction.apply(transaction -> target.insert(aspect, amount, transaction)),
                    0, amount);
        }
        SuctionTarget machine = SuctionTarget.on(neighbours, side);
        return machine == null ? 0 : machine.accept(aspect, amount);
    }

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
            int room = machine.roomFor(wanted, BlockEntityAlchemyProvider.BUFFER_PER_ASPECT);
            if (room <= 0) {
                continue;
            }
            int held = pendingDelivery.getOrDefault(wanted, 0);
            int taken = held == 0 ? ThETransaction.apply(transaction -> provider.takeForLink(wanted, room, transaction)) : 0;
            int available = held + taken;
            if (available <= 0) {
                continue;
            }
            int accepted = machine.accept(wanted, Math.min(room, available));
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
