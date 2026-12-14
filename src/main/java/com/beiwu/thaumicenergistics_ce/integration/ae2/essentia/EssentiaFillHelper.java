package com.beiwu.thaumicenergistics_ce.integration.ae2.essentia;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.networking.energy.IEnergySource;
import appeng.api.networking.energy.IEnergyService;
import appeng.api.implementations.menuobjects.ItemMenuHost;
import appeng.items.tools.powered.WirelessTerminalItem;
import appeng.menu.me.common.MEStorageMenu;
import appeng.api.networking.security.IActionSource;
import appeng.api.storage.MEStorage;
import appeng.api.stacks.AEItemKey;
import net.minecraft.network.chat.Component;
import appeng.api.storage.StorageHelper;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import com.leclowndu93150.thaumaturge.api.essentia.IItemEssentia;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergistics_ce.compat.thaumaturge.TcRegistry;
import com.beiwu.thaumicenergistics_ce.integration.ae2.AEssentiaKey;
import com.beiwu.thaumicenergistics_ce.integration.ae2.AEssentiaKeyType;

public final class EssentiaFillHelper {

    private EssentiaFillHelper() {}

    public static final int JAR_CAPACITY = TcRegistry.jarCapacity();

    public static final int PHIAL_CAPACITY = TcRegistry.phialCapacity();

    public static boolean isSupportedContainer(ItemStack stack) {
        return TcRegistry.isEssentiaContainer(stack);
    }

    public static @Nullable ItemStack takeFilledPhial(
            Level level, MEStorage storage, IActionSource source, Player player, Identifier aspectId) {
        if (aspectId == null) {
            return null;
        }
        AEssentiaKey key = AEssentiaKey.of(aspectId);
        Holder<IAspect> aspect = AEssentiaKeyType.aspectOf(level, aspectId);
        if (key == null || aspect == null) {
            log("take {} refused: the id resolves to no aspect in this level", aspectId);
            tell(player, "thaumicenergistics_ce.gui.essentia.no_aspect", aspectId.toString());
            return null;
        }

        long available = storage.extract(key, Long.MAX_VALUE, Actionable.SIMULATE, source);
        if (available < PHIAL_CAPACITY) {
            log("take {} refused: a phial needs {} and the network holds {}", aspectId,
                    PHIAL_CAPACITY, available);
            tell(player, "thaumicenergistics_ce.gui.essentia.phial_needs", PHIAL_CAPACITY, available);
            return null;
        }

        AEItemKey emptyPhial = AEItemKey.of(TcRegistry.emptyPhials(1));
        if (storage.extract(emptyPhial, 1, Actionable.SIMULATE, source) < 1) {
            log("take {} refused: the network holds no empty phial", aspectId);
            tell(player, "thaumicenergistics_ce.gui.essentia.no_empty_phial");
            return null;
        }

        if (storage.extract(emptyPhial, 1, Actionable.MODULATE, source) < 1) {
            // 模拟之后又抽不到：网络变了。此刻一点源质都还没扣，直接退出。
            log("take {} refused: the empty phial vanished between the check and the take", aspectId);
            tell(player, "thaumicenergistics_ce.gui.essentia.no_empty_phial");
            return null;
        }
        long taken = storage.extract(key, PHIAL_CAPACITY, Actionable.MODULATE, source);
        if (taken < PHIAL_CAPACITY) {
            if (storage.insert(emptyPhial, 1, Actionable.MODULATE, source) < 1) {
                give(player, emptyPhial.toStack());
            }
            returnEssentia(player, storage, key, taken, source);
            log("take {} refused: the network gave {} of the {}", aspectId, taken, PHIAL_CAPACITY);
            tell(player, "thaumicenergistics_ce.gui.essentia.network_empty", key.getId().toString());
            return null;
        }
        log("take {} ok: {} into a phial", aspectId, PHIAL_CAPACITY);
        return TcRegistry.filledPhial(aspect, PHIAL_CAPACITY);
    }

    private static void tell(Player player, String key, Object... args) {
        player.sendOverlayMessage(Component.translatable(key, args));
    }

    public static boolean isContainerEmpty(ItemStack stack) {
        return isSupportedContainer(stack) && contents(stack) == null;
    }

    /** The menu replaces one input only after a successful fill. */
    public static ItemStack fillOneFromNetwork(
            Level level,
            MEStorage storage,
            IEnergySource energy,
            IActionSource source,
            Player player,
            ItemStack carried,
            Identifier aspectId) {
        if (carried.isEmpty() || aspectId == null) {
            return ItemStack.EMPTY;
        }
        if (!isSupportedContainer(carried)) {
            log("fill {} refused: held item is not a jar or a phial", aspectId);
            return ItemStack.EMPTY;
        }

        AEssentiaKey key = AEssentiaKey.of(aspectId);
        long available = storage.extract(key, Long.MAX_VALUE, Actionable.SIMULATE, source);
        if (available <= 0) {
            log("fill {} refused: the network reports {} available for {}", aspectId, available, key);
            dumpEssentia(storage);
            return ItemStack.EMPTY;
        }

        if (contents(carried) != null) {
            log("fill {} refused: the held {} already holds {}", aspectId, carried.getItem(), contents(carried));
            return ItemStack.EMPTY;
        }

        if (TcRegistry.isPhial(carried)) {
            Holder<IAspect> aspect = AEssentiaKeyType.aspectOf(level, aspectId);
            if (aspect == null) {
                log("fill {} refused: the id resolves to no aspect in this level", aspectId);
                return ItemStack.EMPTY;
            }
            if (available < PHIAL_CAPACITY) {
                log("fill {} refused: a phial needs {} and the network holds {}", aspectId,
                        PHIAL_CAPACITY, available);
                tell(player, "thaumicenergistics_ce.gui.essentia.phial_needs", PHIAL_CAPACITY, available);
                return ItemStack.EMPTY;
            }
            long taken = storage.extract(key, PHIAL_CAPACITY, Actionable.MODULATE, source);
            if (taken < PHIAL_CAPACITY) {
                if (taken > 0) {
                    returnEssentia(player, storage, key, taken, source);
                }
                return ItemStack.EMPTY;
            }
            ItemStack filled = carried.copyWithCount(1);
            filled.getCapability(EssentiaCapabilities.CONTAINER)
                    .setAspects(AspectList.of(new AspectInstance(aspect, PHIAL_CAPACITY)));
            log("fill {} ok: {} into a phial", aspectId, PHIAL_CAPACITY);
            return filled;
        }

        if (carried.getCapability(EssentiaCapabilities.CONTAINER) == null) {
            return ItemStack.EMPTY;
        }
        long wanted = Math.min(available, TcRegistry.capacityOf(carried));
        if (wanted <= 0) return ItemStack.EMPTY;
        long taken = storage.extract(key, wanted, Actionable.MODULATE, source);
        if (taken <= 0) {
            return ItemStack.EMPTY;
        }
        Holder<IAspect> aspect = AEssentiaKeyType.aspectOf(level, aspectId);
        if (aspect == null) {
            returnEssentia(player, storage, key, taken, source);
            return ItemStack.EMPTY;
        }
        ItemStack filled = carried.copyWithCount(1);
        IItemEssentia view = filled.getCapability(EssentiaCapabilities.CONTAINER);
        if (view == null) {
            returnEssentia(player, storage, key, taken, source);
            return ItemStack.EMPTY;
        }
        view.setAspects(AspectList.of(new AspectInstance(aspect, (int) taken)));
        log("fill {} ok: {} of {} into a jar", aspectId, taken, available);
        return filled;
    }

    private static void log(String message, Object... args) {
    }

    public static void dumpEssentia(MEStorage storage) {
        int total = 0;
        int aspects = 0;
        for (var entry : storage.getAvailableStacks()) {
            total++;
            if (entry.getKey() instanceof AEssentiaKey) {
                aspects++;
                if (aspects <= 24) {
                    log("  network holds {} x {}", entry.getLongValue(), entry.getKey());
                }
            }
        }
        log("  network holds {} aspects, and {} keys in all", aspects, total);
    }

    public record DepositResult(ItemStack remaining, List<ItemStack> overflow) {
        private static DepositResult unchanged(ItemStack stack) {
            return new DepositResult(stack, List.of());
        }
    }

    public static @Nullable DepositResult emptyIntoNetwork(
            MEStorage storage,
            IEnergySource energy,
            IActionSource source,
            ItemStack stack) {
        if (!isSupportedContainer(stack)) {
            log("deposit refused: {} is not a jar or a phial", stack.getItem());
            return null;
        }
        IItemEssentia container = stack.getCapability(EssentiaCapabilities.CONTAINER);
        if (container == null) {
            log("deposit refused: {} carries no essentia container capability", stack.getItem());
            return null;
        }
        int count = stack.getCount();
        if (count <= 0) {
            return DepositResult.unchanged(stack);
        }
        AspectList aspects = container.getAspects();
        if (aspects == null || aspects.isEmpty()) {
            log("deposit refused: {} x{} reports no aspects at all ({})", stack.getItem(), count, aspects);
            return DepositResult.unchanged(stack);
        }
        log("deposit asked: {} x{} holds {}", stack.getItem(), count, aspects);

        List<AEssentiaKey> keys = new ArrayList<>(aspects.size());
        List<Long> totals = new ArrayList<>(aspects.size());
        for (AspectInstance entry : aspects.entries()) {
            int perItem = entry.amount();
            if (perItem <= 0) {
                continue;
            }
            Identifier id = entry.aspect().unwrapKey().map(key -> key.identifier()).orElse(null);
            if (id == null) {
                log("deposit refused: {} is not backed by the registry, so it has no id to store",
                        entry.aspect());
                return DepositResult.unchanged(stack);
            }
            long total = (long) perItem * count;
            long accepted = storage.insert(AEssentiaKey.of(id), total, Actionable.SIMULATE, source);
            if (accepted < total) {
                log("deposit refused: the network takes {} of the {} it was asked for {}", accepted, total, id);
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
            source.player().ifPresent(player -> tell(player, "thaumicenergistics_ce.gui.essentia.no_power"));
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
                log("deposit stopped: only {} of {} {} made it in", moved, totals.get(i), keys.get(i));
                boolean restored = true;
                for (int j = 0; j <= i; j++) {
                    if (inserted[j] == 0) {
                        continue;
                    }
                    long withdrawn = storage.extract(keys.get(j), inserted[j], Actionable.MODULATE, source);
                    inserted[j] -= Math.clamp(withdrawn, 0L, inserted[j]);
                    restored &= inserted[j] == 0;
                }
                double refund = 0;
                for (int j = 0; j <= i; j++) {
                    double retainedCost = inserted[j] / Math.max(1.0, keys.get(j).getAmountPerOperation());
                    refund += Math.max(0, paid[j] - PowerMultiplier.CONFIG.multiply(retainedCost));
                }
                refundDepositPower(source.player().orElse(null), energy, source, refund);
                return restored ? DepositResult.unchanged(stack) : remainingContainers(stack, aspects, keys, inserted);
            }
        }

        log("deposit ok: {} key(s) of {} x{} moved into the network", keys.size(), stack.getItem(), count);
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

    private static void refundDepositPower(@Nullable Player player, IEnergySource energy, IActionSource source, double refund) {
        if (refund <= 0) {
            return;
        }
        if (energy instanceof IEnergyService service) {
            service.injectPower(refund, Actionable.MODULATE);
        } else if (player != null && player.containerMenu instanceof MEStorageMenu menu
                && menu.getHost() instanceof ItemMenuHost<?> host
                && host.getItem() instanceof WirelessTerminalItem terminal) {
            terminal.injectAEPower(host.getItemStack(), refund, Actionable.MODULATE);
        } else {
            source.machine().ifPresent(machine -> {
                var node = machine.getActionableNode();
                if (node != null && node.getGrid() != null) {
                    node.getGrid().getEnergyService().injectPower(refund, Actionable.MODULATE);
                }
            });
        }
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

    private static @Nullable AspectList contents(ItemStack stack) {
        IItemEssentia container = stack.getCapability(EssentiaCapabilities.CONTAINER);
        if (container != null) {
            AspectList aspects = container.getAspects();
            if (aspects != null && !aspects.isEmpty()) {
                return aspects;
            }
        }
        return null;
    }

    private static void returnEssentia(Player player, MEStorage storage, AEssentiaKey key, long amount,
            IActionSource source) {
        if (amount <= 0) {
            return;
        }
        long returned = storage.insert(key, amount, Actionable.MODULATE,
                new com.beiwu.thaumicenergistics_ce.integration.ae2.bus.EssentiaBusActionSource(source));
        if (returned < amount) {
            List<ItemStack> recovered = new ArrayList<>();
            key.addDrops(amount - returned, recovered, player.level(), player.blockPosition());
            recovered.forEach(stack -> give(player, stack));
        }
    }

    private static void give(Player player, ItemStack stack) {
        player.getInventory().placeItemBackInInventory(stack);
    }
}
