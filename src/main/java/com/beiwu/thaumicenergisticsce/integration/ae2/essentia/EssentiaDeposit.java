package com.beiwu.thaumicenergisticsce.integration.ae2.essentia;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.networking.energy.IEnergySource;
import appeng.api.networking.security.IActionSource;
import appeng.api.storage.MEStorage;
import appeng.api.storage.StorageHelper;
import com.beiwu.thaumicenergisticsce.compat.thaumaturge.TcRegistry;
import com.beiwu.thaumicenergisticsce.integration.ae2.AEssentiaKey;
import com.beiwu.thaumicenergisticsce.integration.ae2.essentia.EssentiaFillHelper.DepositResult;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import com.leclowndu93150.thaumaturge.api.essentia.IItemEssentia;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

final class EssentiaDeposit {
    private EssentiaDeposit() {}

    static @Nullable DepositResult emptyIntoNetwork(
            MEStorage storage,
            IEnergySource energy,
            IActionSource source,
            Player player,
            ItemStack stack) {
        if (!EssentiaFillHelper.isSupportedContainer(stack)) {
            EssentiaFillHelper.log("deposit refused: {} is not a jar or a phial", stack.getItem());
            return null;
        }
        IItemEssentia container = stack.getCapability(EssentiaCapabilities.CONTAINER);
        if (container == null) {
            EssentiaFillHelper.log("deposit refused: {} carries no essentia container capability", stack.getItem());
            return null;
        }
        int count = stack.getCount();
        if (count <= 0) {
            return DepositResult.unchanged(stack);
        }
        AspectList aspects = container.getAspects();
        if (aspects == null || aspects.isEmpty()) {
            EssentiaFillHelper.log("deposit refused: {} x{} reports no aspects at all ({})", stack.getItem(), count, aspects);
            return DepositResult.unchanged(stack);
        }
        EssentiaFillHelper.log("deposit asked: {} x{} holds {}", stack.getItem(), count, aspects);

        List<AEssentiaKey> keys = new ArrayList<>(aspects.size());
        List<Long> totals = new ArrayList<>(aspects.size());
        for (AspectInstance entry : aspects.entries()) {
            int perItem = entry.amount();
            if (perItem <= 0) {
                continue;
            }
            ResourceLocation id = entry.aspect().unwrapKey().map(key -> key.location()).orElse(null);
            if (id == null) {
                EssentiaFillHelper.log("deposit refused: {} is not backed by the registry, so it has no id to store",
                        entry.aspect());
                return DepositResult.unchanged(stack);
            }
            long total = (long) perItem * count;
            long accepted = storage.insert(AEssentiaKey.of(id), total, Actionable.SIMULATE, source);
            if (accepted < total) {
                EssentiaFillHelper.log("deposit refused: the network takes {} of the {} it was asked for {}", accepted, total, id);
                EssentiaFillHelper.tell(player, "thaumicenergisticsce.gui.essentia.network_full");
                return DepositResult.unchanged(stack);
            }
            keys.add(AEssentiaKey.of(id));
            totals.add(total);
        }
        if (keys.isEmpty()) {
            return DepositResult.unchanged(stack);
        }

        double requiredPower = 0;
        for (int i = 0; i < keys.size(); i++) {
            requiredPower += totals.get(i) / Math.max(1.0, keys.get(i).getAmountPerOperation());
        }
        if (energy.extractAEPower(requiredPower, Actionable.SIMULATE, PowerMultiplier.CONFIG) + 1.0e-6 < requiredPower) {
            EssentiaFillHelper.tell(player, "thaumicenergisticsce.gui.essentia.no_power");
            return DepositResult.unchanged(stack);
        }

        long[] inserted = new long[keys.size()];
        double[] paid = new double[keys.size()];
        for (int i = 0; i < keys.size(); i++) {
            int entry = i;
            IEnergySource trackedEnergy = (amount, mode, multiplier) -> {
                double extracted = energy.extractAEPower(amount, mode, multiplier);
                if (mode == Actionable.MODULATE) {
                    paid[entry] += multiplier.multiply(extracted);
                }
                return extracted;
            };
            long moved = StorageHelper.poweredInsert(trackedEnergy, storage, keys.get(i), totals.get(i), source);
            inserted[i] = moved;
            if (moved < totals.get(i)) {
                EssentiaFillHelper.log("deposit stopped: only {} of {} {} made it in", moved, totals.get(i), keys.get(i));
                boolean restored = true;
                for (int j = 0; j <= i; j++) {
                    if (inserted[j] == 0) {
                        continue;
                    }
                    long withdrawn = storage.extract(keys.get(j), inserted[j], Actionable.MODULATE, source);
                    inserted[j] -= Math.clamp(withdrawn, 0L, inserted[j]);
                    restored &= inserted[j] == 0;
                }
                EssentiaFillHelper.tell(player, "thaumicenergisticsce.gui.essentia.no_power");
                double refund = 0;
                for (int j = 0; j <= i; j++) {
                    double retainedCost = inserted[j] / Math.max(1.0, keys.get(j).getAmountPerOperation());
                    refund += Math.max(0, paid[j] - PowerMultiplier.CONFIG.multiply(retainedCost));
                }
                EssentiaFillHelper.refundPower(player, energy, source, refund);
                return restored ? DepositResult.unchanged(stack) : remainingContainers(stack, aspects, keys, inserted);
            }
        }

        EssentiaFillHelper.log("deposit ok: {} key(s) of {} x{} moved into the network", keys.size(), stack.getItem(), count);
        ItemStack empty = stack.copyWithCount(1);
        ItemStack labels = TcRegistry.detachJarLabels(empty);
        empty.getCapability(EssentiaCapabilities.CONTAINER).setAspects(AspectList.EMPTY);
        empty.setCount(Math.min(count, empty.getMaxStackSize()));
        List<ItemStack> overflow = new ArrayList<>();
        for (int left = count - empty.getCount(); left > 0; ) {
            int batch = Math.min(left, empty.getMaxStackSize());
            overflow.add(empty.copyWithCount(batch));
            left -= batch;
        }
        if (!labels.isEmpty()) overflow.add(labels.copyWithCount(count));
        return new DepositResult(empty, List.copyOf(overflow));
    }

    private static DepositResult remainingContainers(
            ItemStack original, AspectList contents, List<AEssentiaKey> keys, long[] inserted) {
        List<AspectInstance> entries = contents.entries().stream().filter(entry -> entry.amount() > 0).toList();
        long[] remaining = new long[keys.size()];
        for (int i = 0; i < remaining.length; i++) {
            remaining[i] = (long) entries.get(i).amount() * original.getCount() - inserted[i];
        }
        List<ItemStack> containers = new ArrayList<>();
        int labels = 0;
        for (int item = 0; item < original.getCount(); item++) {
            AspectList left = AspectList.EMPTY;
            for (int i = 0; i < remaining.length; i++) {
                int amount = (int) Math.min(entries.get(i).amount(), remaining[i]);
                if (amount > 0) {
                    left = left.add(entries.get(i).aspect(), amount);
                    remaining[i] -= amount;
                }
            }
            ItemStack container = original.copyWithCount(1);
            if (left.isEmpty()) {
                labels += TcRegistry.detachJarLabels(container).getCount();
            }
            container.getCapability(EssentiaCapabilities.CONTAINER).setAspects(left);
            ItemStack previous = containers.isEmpty() ? ItemStack.EMPTY : containers.getLast();
            if (!previous.isEmpty() && ItemStack.isSameItemSameComponents(previous, container)
                    && previous.getCount() < previous.getMaxStackSize()) {
                previous.grow(1);
            } else {
                containers.add(container);
            }
        }
        ItemStack first = containers.removeFirst();
        if (labels > 0) {
            containers.add(TcRegistry.jarLabels(labels));
        }
        return new DepositResult(first, List.copyOf(containers));
    }
}
