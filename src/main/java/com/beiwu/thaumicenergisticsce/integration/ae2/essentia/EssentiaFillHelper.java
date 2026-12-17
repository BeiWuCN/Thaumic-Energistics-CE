package com.beiwu.thaumicenergisticsce.integration.ae2.essentia;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.implementations.menuobjects.ItemMenuHost;
import appeng.api.networking.energy.IEnergyService;
import appeng.api.networking.energy.IEnergySource;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.MEStorage;
import appeng.items.tools.powered.WirelessTerminalItem;
import appeng.menu.me.common.MEStorageMenu;
import com.beiwu.thaumicenergisticsce.compat.thaumaturge.TcAura;
import com.beiwu.thaumicenergisticsce.compat.thaumaturge.TcRegistry;
import com.beiwu.thaumicenergisticsce.integration.ae2.AEssentiaKey;
import com.beiwu.thaumicenergisticsce.integration.ae2.AEssentiaKeyType;
import com.beiwu.thaumicenergisticsce.util.ThELog;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import com.leclowndu93150.thaumaturge.api.essentia.IItemEssentia;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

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
            Level level, MEStorage storage, IEnergySource energy, IActionSource source, Player player, ResourceLocation aspectId) {
        if (aspectId == null) {
            return null;
        }
        AEssentiaKey key = AEssentiaKey.of(aspectId);
        Holder<IAspect> aspect = AEssentiaKeyType.aspectOf(level, aspectId);
        if (key == null || aspect == null) {
            log("take {} refused: the id resolves to no aspect in this level", aspectId);
            tell(player, "thaumicenergisticsce.gui.essentia.no_aspect", aspectId.toString());
            return null;
        }

        long available = storage.extract(key, Long.MAX_VALUE, Actionable.SIMULATE, source);
        if (available < PHIAL_CAPACITY) {
            log("take {} refused: a phial needs {} and the network holds {}", aspectId,
                    PHIAL_CAPACITY, available);
            tell(player, "thaumicenergisticsce.gui.essentia.phial_needs", PHIAL_CAPACITY, available);
            return null;
        }

        AEItemKey emptyPhial = AEItemKey.of(TcRegistry.emptyPhials(1));
        if (storage.extract(emptyPhial, 1, Actionable.SIMULATE, source) < 1) {
            log("take {} refused: the network holds no empty phial", aspectId);
            tell(player, "thaumicenergisticsce.gui.essentia.no_empty_phial");
            return null;
        }

        double cost = extractionCost(key, PHIAL_CAPACITY) + 1.0;
        if (!payExtraction(player, energy, source, cost)) return null;
        if (storage.extract(emptyPhial, 1, Actionable.MODULATE, source) < 1) {
            refundPower(player, energy, source, PowerMultiplier.CONFIG.multiply(cost));
            // 模拟之后又抽不到：网络变了。此刻一点源质都还没扣，直接退出。
            log("take {} refused: the empty phial vanished between the check and the take", aspectId);
            tell(player, "thaumicenergisticsce.gui.essentia.no_empty_phial");
            return null;
        }
        long taken = storage.extract(key, PHIAL_CAPACITY, Actionable.MODULATE, source);
        if (taken < PHIAL_CAPACITY) {
            refundPower(player, energy, source, PowerMultiplier.CONFIG.multiply(cost));
            if (storage.insert(emptyPhial, 1, Actionable.MODULATE, source) < 1) {
                give(player, emptyPhial.toStack());
            }
            returnEssentia(player, storage, key, taken, source);
            log("take {} refused: the network gave {} of the {}", aspectId, taken, PHIAL_CAPACITY);
            tell(player, "thaumicenergisticsce.gui.essentia.network_empty", key.getId().toString());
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
            tell(player, "thaumicenergisticsce.gui.essentia.network_empty", key.getId().toString());
            return ItemStack.EMPTY;
        }

        // 容器里已有东西时不再接受第二种要素：照抽一整瓶就是白扔源质。
        if (contents(carried) != null) {
            log("fill {} refused: the held {} already holds {}", aspectId, carried.getItem(), contents(carried));
            tell(player, "thaumicenergisticsce.gui.essentia.container_not_empty");
            return ItemStack.EMPTY;
        }

        // 瓶子整瓶填或完全不填；返回的是另一个物品堆，不是原来那个。
        if (TcRegistry.isPhial(carried)) {
            Holder<IAspect> aspect = AEssentiaKeyType.aspectOf(level, aspectId);
            if (aspect == null) {
                log("fill {} refused: the id resolves to no aspect in this level", aspectId);
                tell(player, "thaumicenergisticsce.gui.essentia.no_aspect", aspectId.toString());
                return ItemStack.EMPTY;
            }
            if (available < PHIAL_CAPACITY) {
                // 最常见的拒绝：瓶子要整瓶，差一点也不填。
                log("fill {} refused: a phial needs {} and the network holds {}", aspectId,
                        PHIAL_CAPACITY, available);
                tell(player, "thaumicenergisticsce.gui.essentia.phial_needs", PHIAL_CAPACITY, available);
                return ItemStack.EMPTY;
            }
            double cost = extractionCost(key, PHIAL_CAPACITY);
            if (!payExtraction(player, energy, source, cost)) return ItemStack.EMPTY;
            long taken = storage.extract(key, PHIAL_CAPACITY, Actionable.MODULATE, source);
            if (taken < PHIAL_CAPACITY) {
                refundPower(player, energy, source, PowerMultiplier.CONFIG.multiply(cost));
                // 把已取出的部分放回去，别让部分抽取销毁源质。
                if (taken > 0) {
                    returnEssentia(player, storage, key, taken, source);
                }
                log("fill {} refused: the network gave {} of the {} a phial needs", aspectId,
                        taken, PHIAL_CAPACITY);
                tell(player, "thaumicenergisticsce.gui.essentia.network_empty", key.getId().toString());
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
        double cost = extractionCost(key, wanted);
        if (!payExtraction(player, energy, source, cost)) return ItemStack.EMPTY;
        long taken = storage.extract(key, wanted, Actionable.MODULATE, source);
        refundPower(player, energy, source, PowerMultiplier.CONFIG.multiply(extractionCost(key, wanted - taken)));
        if (taken <= 0) {
            log("fill {} refused: the network gave none of the {} offered", aspectId, wanted);
            tell(player, "thaumicenergisticsce.gui.essentia.network_empty", key.getId().toString());
            return ItemStack.EMPTY;
        }
        Holder<IAspect> aspect = AEssentiaKeyType.aspectOf(level, aspectId);
        if (aspect == null) {
            refundPower(player, energy, source, PowerMultiplier.CONFIG.multiply(extractionCost(key, taken)));
            returnEssentia(player, storage, key, taken, source);
            log("fill {} refused: the id resolves to no aspect in this level", aspectId);
            tell(player, "thaumicenergisticsce.gui.essentia.no_aspect", aspectId.toString());
            return ItemStack.EMPTY;
        }
        ItemStack filled = carried.copyWithCount(1);
        // 能力是一份绑定到「被问的那个堆」的视图，副本得有自己的；
        // 而且要在手牌堆缩小之前取到：取不到时源质还能退回网络，之后就只能白丢。
        IItemEssentia filledView = filled.getCapability(EssentiaCapabilities.CONTAINER);
        if (filledView == null) {
            refundPower(player, energy, source, PowerMultiplier.CONFIG.multiply(extractionCost(key, taken)));
            returnEssentia(player, storage, key, taken, source);
            return ItemStack.EMPTY;
        }
        filledView.setAspects(AspectList.of(new AspectInstance(aspect, (int) taken)));
        log("fill {} ok: {} of {} into a jar", aspectId, taken, available);
        return filled;
    }

    static void log(String message, Object... args) {
        ThELog.LOG.debug("[essentia-terminal] " + message, args);
    }

    static void tell(Player player, String key, Object... args) {
        player.displayClientMessage(Component.translatable(key, args), true);
    }

    public record DepositResult(ItemStack remaining, List<ItemStack> overflow) {
        static DepositResult unchanged(ItemStack stack) {
            return new DepositResult(stack, List.of());
        }
    }

    public static @Nullable DepositResult emptyIntoNetwork(
            MEStorage storage,
            IEnergySource energy,
            IActionSource source,
            Player player,
            ItemStack stack) {
        return EssentiaDeposit.emptyIntoNetwork(storage, energy, source, player, stack);
    }

    static double extractionCost(AEssentiaKey key, long amount) {
        return amount / Math.max(1.0, key.getAmountPerOperation());
    }

    private static boolean payExtraction(Player player, IEnergySource energy, IActionSource source, double cost) {
        if (energy.extractAEPower(cost, Actionable.SIMULATE, PowerMultiplier.CONFIG) + 1.0e-6 >= cost) {
            double paid = energy.extractAEPower(cost, Actionable.MODULATE, PowerMultiplier.CONFIG);
            if (paid + 1.0e-6 >= cost) return true;
            refundPower(player, energy, source, PowerMultiplier.CONFIG.multiply(paid));
        }
        tell(player, "thaumicenergisticsce.gui.essentia.no_power");
        return false;
    }

    static void refundPower(Player player, IEnergySource energy, IActionSource source, double refund) {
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
                new com.beiwu.thaumicenergisticsce.integration.ae2.bus.EssentiaBusActionSource(source));
        if (returned < amount) {
            TcAura.spillEssentia(player.level(), player.blockPosition(), amount - returned);
        }
    }

    private static void give(Player player, ItemStack stack) {
        player.getInventory().placeItemBackInInventory(stack);
    }
}
