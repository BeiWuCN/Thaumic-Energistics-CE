package com.beiwu.thaumicenergistics_ce.integration.ae2.essentia;

import appeng.api.stacks.AEItemKey;
import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.networking.energy.IEnergySource;
import appeng.api.networking.energy.IEnergyService;
import appeng.api.implementations.menuobjects.ItemMenuHost;
import appeng.items.tools.powered.WirelessTerminalItem;
import appeng.menu.me.common.MEStorageMenu;
import appeng.api.networking.security.IActionSource;
import appeng.api.storage.MEStorage;
import appeng.api.storage.StorageHelper;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import com.leclowndu93150.thaumaturge.api.essentia.IItemEssentia;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergistics_ce.compat.thaumaturge.TcRegistry;
import com.beiwu.thaumicenergistics_ce.integration.ae2.AEssentiaKey;
import com.beiwu.thaumicenergistics_ce.integration.ae2.AEssentiaKeyType;
import com.beiwu.thaumicenergistics_ce.util.ThELog;

/**
 * 在容器物品与 ME 网络之间搬源质，移植自参考构建的 {@code EssentiaFillHelper}。
 * 先模拟后执行，部分拒绝就回滚，缩小前先复制：防复制也防丢失。
 * 瓶子整瓶填（{@code TcRegistry.phialCapacity()}）或完全不填；罐子按网络允许的量填，不被消耗。
 * 要素水晶与魔力豆也注册了同一个容器能力，但写回时数量被截断成 1，当容器用会丢源质、
 * 无要素的魔力豆还会被定时器重新赋要素而能刷，所以已在 {@code TcRegistry.isEssentiaContainer}
 * 里按物品排除；{@link #isSupportedContainer} 是唯一的闸门。
 */
public final class EssentiaFillHelper {

    private EssentiaFillHelper() {}

    /** 罐子容量，取 Thaumaturge 的数值（{@code TcRegistry.jarCapacity()}）。 */
    public static final int JAR_CAPACITY = TcRegistry.jarCapacity();

    public static final int PHIAL_CAPACITY = TcRegistry.phialCapacity();

    /** 不走源质容器能力：标签、水晶、魔力豆填不了。 */
    public static boolean isSupportedContainer(ItemStack stack) {
        return TcRegistry.isEssentiaContainer(stack);
    }

    /**
     * 桶同款：手上没容器时，从网络里取一个空瓶子就地灌满，交回玩家。
     * <p>AE2 的流体终端点条目就是这么办的——看 {@code MEStorageMenu.tryFillContainerItem}
     * 头一段：光标空着、要的又是流体时，先从网络抽一个空桶放上去，再灌。这里照做，
     * 只是换成源质与瓶子。同样要求网络里真的有空瓶：凭空变一个出来不是同款。
     * <p>源质不到一整瓶，或网络里没有空瓶，都不做；已经抽出的空瓶退回网络，
     * 不留半个状态。
     */
    public static @Nullable ItemStack takeFilledPhial(
            Level level, MEStorage storage, IActionSource source, Player player, ResourceLocation aspectId) {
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
            ResourceLocation aspectId) {
        if (carried.isEmpty() || aspectId == null) {
            return ItemStack.EMPTY;
        }
        if (!isSupportedContainer(carried)) {
            log("fill {} refused: held item is not a jar or a phial", aspectId);
            return ItemStack.EMPTY;
        }

        AEssentiaKey key = AEssentiaKey.of(aspectId);
        // 用模拟抽取。读 key 计数是每个存储元件一份完整拷贝，
        // 而这里跑在玩家能随便重复的点击上。
        long available = storage.extract(key, Long.MAX_VALUE, Actionable.SIMULATE, source);
        if (available <= 0) {
            log("fill {} refused: the network reports {} available for {}", aspectId, available, key);
            dumpEssentia(storage);
            tell(player, "thaumicenergistics_ce.gui.essentia.network_empty", key.getId().toString());
            return ItemStack.EMPTY;
        }

        // 容器里已有东西时不再接受第二种要素：照抽一整瓶就是白扔源质。
        if (contents(carried) != null) {
            log("fill {} refused: the held {} already holds {}", aspectId, carried.getItem(), contents(carried));
            tell(player, "thaumicenergistics_ce.gui.essentia.container_not_empty");
            return ItemStack.EMPTY;
        }

        // 瓶子整瓶填或完全不填；返回的是另一个物品堆，不是原来那个。
        if (TcRegistry.isPhial(carried)) {
            Holder<IAspect> aspect = AEssentiaKeyType.aspectOf(level, aspectId);
            if (aspect == null) {
                log("fill {} refused: the id resolves to no aspect in this level", aspectId);
                tell(player, "thaumicenergistics_ce.gui.essentia.no_aspect", aspectId.toString());
                return ItemStack.EMPTY;
            }
            if (available < PHIAL_CAPACITY) {
                // 最常见的拒绝：瓶子要整瓶，差一点也不填。
                log("fill {} refused: a phial needs {} and the network holds {}", aspectId,
                        PHIAL_CAPACITY, available);
                tell(player, "thaumicenergistics_ce.gui.essentia.phial_needs", PHIAL_CAPACITY, available);
                return ItemStack.EMPTY;
            }
            long taken = storage.extract(key, PHIAL_CAPACITY, Actionable.MODULATE, source);
            if (taken < PHIAL_CAPACITY) {
                // 把已取出的部分放回去，别让部分抽取销毁源质。
                if (taken > 0) {
                    returnEssentia(player, storage, key, taken, source);
                }
                log("fill {} refused: the network gave {} of the {} a phial needs", aspectId,
                        taken, PHIAL_CAPACITY);
                tell(player, "thaumicenergistics_ce.gui.essentia.network_empty", key.getId().toString());
                return ItemStack.EMPTY;
            }
            ItemStack filled = carried.copyWithCount(1);
            filled.getCapability(EssentiaCapabilities.CONTAINER)
                    .setAspects(AspectList.of(new AspectInstance(aspect, PHIAL_CAPACITY)));
            log("fill {} ok: {} into a phial", aspectId, PHIAL_CAPACITY);
            return filled;
        }

        IItemEssentia container = carried.getCapability(EssentiaCapabilities.CONTAINER);
        if (container == null) {
            return ItemStack.EMPTY;
        }
        long wanted = Math.min(available, JAR_CAPACITY);
        long taken = storage.extract(key, wanted, Actionable.MODULATE, source);
        if (taken <= 0) {
            log("fill {} refused: the network gave none of the {} offered", aspectId, wanted);
            tell(player, "thaumicenergistics_ce.gui.essentia.network_empty", key.getId().toString());
            return ItemStack.EMPTY;
        }
        Holder<IAspect> aspect = AEssentiaKeyType.aspectOf(level, aspectId);
        if (aspect == null) {
            returnEssentia(player, storage, key, taken, source);
            log("fill {} refused: the id resolves to no aspect in this level", aspectId);
            tell(player, "thaumicenergistics_ce.gui.essentia.no_aspect", aspectId.toString());
            return ItemStack.EMPTY;
        }
        ItemStack filled = carried.copyWithCount(1);
        // 能力是一份绑定到「被问的那个堆」的视图，副本得有自己的；
        // 而且要在手牌堆缩小之前取到：取不到时源质还能退回网络，之后就只能白丢。
        IItemEssentia filledView = filled.getCapability(EssentiaCapabilities.CONTAINER);
        if (filledView == null) {
            returnEssentia(player, storage, key, taken, source);
            return ItemStack.EMPTY;
        }
        filledView.setAspects(AspectList.of(new AspectInstance(aspect, (int) taken)));
        log("fill {} ok: {} of {} into a jar", aspectId, taken, available);
        return filled;
    }

    private static void log(String message, Object... args) {
        ThELog.LOG.info("[essentia-terminal] " + message, args);
    }

    /**
     * 拒绝同时告诉玩家和日志。罐子看起来一直满，跟手势没跑过一模一样，
     * 分不清就只能每次都出声。
     */
    private static void tell(Player player, String key, Object... args) {
        player.displayClientMessage(Component.translatable(key, args), true);
    }

    /**
     * 打印存储服务声称持有的东西。排查用：屏幕列出几十种要素，
     * 而服务端的 available-stacks 调用除最后一次存入外全答 0。
     */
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
            Player player,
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
            ResourceLocation id = entry.aspect().unwrapKey().map(key -> key.location()).orElse(null);
            if (id == null) {
                log("deposit refused: {} is not backed by the registry, so it has no id to store",
                        entry.aspect());
                return DepositResult.unchanged(stack);
            }
            long total = (long) perItem * count;
            long accepted = storage.insert(AEssentiaKey.of(id), total, Actionable.SIMULATE, source);
            if (accepted < total) {
                log("deposit refused: the network takes {} of the {} it was asked for {}", accepted, total, id);
                tell(player, "thaumicenergistics_ce.gui.essentia.network_full");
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
            tell(player, "thaumicenergistics_ce.gui.essentia.no_power");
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
                tell(player, "thaumicenergistics_ce.gui.essentia.no_power");
                double refund = 0;
                for (int j = 0; j <= i; j++) {
                    double retainedCost = inserted[j] / Math.max(1.0, keys.get(j).getAmountPerOperation());
                    refund += Math.max(0, paid[j] - PowerMultiplier.CONFIG.multiply(retainedCost));
                }
                refundDepositPower(player, energy, source, refund);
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

    private static void refundDepositPower(Player player, IEnergySource energy, IActionSource source, double refund) {
        if (refund <= 0) {
            return;
        }
        if (energy instanceof IEnergyService service) {
            service.injectPower(refund, Actionable.MODULATE);
        } else if (player.containerMenu instanceof MEStorageMenu menu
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
