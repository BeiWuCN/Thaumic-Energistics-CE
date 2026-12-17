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
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import com.leclowndu93150.thaumaturge.api.essentia.IItemEssentia;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

public final class EssentiaFillHelper {

    private EssentiaFillHelper() {}

    public static final int JAR_CAPACITY = TcRegistry.jarCapacity();

    public static final int PHIAL_CAPACITY = TcRegistry.phialCapacity();

    public static boolean isSupportedContainer(ItemStack stack) {
        return TcRegistry.isEssentiaContainer(stack);
    }

    public static @Nullable ItemStack takeFilledPhial(
            Level level, MEStorage storage, IEnergySource energy, IActionSource source, Player player, Identifier aspectId) {
        if (aspectId == null) {
            return null;
        }
        AEssentiaKey key = AEssentiaKey.of(aspectId);
        Holder<IAspect> aspect = AEssentiaKeyType.aspectOf(level, aspectId);
        if (key == null || aspect == null) {
            tell(player, "thaumicenergisticsce.gui.essentia.no_aspect", aspectId.toString());
            return null;
        }

        long available = storage.extract(key, Long.MAX_VALUE, Actionable.SIMULATE, source);
        if (available < PHIAL_CAPACITY) {
            tell(player, "thaumicenergisticsce.gui.essentia.phial_needs", PHIAL_CAPACITY, available);
            return null;
        }

        AEItemKey emptyPhial = AEItemKey.of(TcRegistry.emptyPhials(1));
        if (storage.extract(emptyPhial, 1, Actionable.SIMULATE, source) < 1) {
            tell(player, "thaumicenergisticsce.gui.essentia.no_empty_phial");
            return null;
        }

        double cost = extractionCost(key, PHIAL_CAPACITY) + 1.0;
        if (!payExtraction(player, energy, source, cost)) return null;
        if (storage.extract(emptyPhial, 1, Actionable.MODULATE, source) < 1) {
            refundPower(player, energy, source, PowerMultiplier.CONFIG.multiply(cost));
            // 模拟之后又抽不到：网络变了。此刻一点源质都还没扣，直接退出。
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
            tell(player, "thaumicenergisticsce.gui.essentia.network_empty", key.getId().toString());
            return null;
        }
        return TcRegistry.filledPhial(aspect, PHIAL_CAPACITY);
    }

    static void tell(Player player, String key, Object... args) {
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
            return ItemStack.EMPTY;
        }

        AEssentiaKey key = AEssentiaKey.of(aspectId);
        long available = storage.extract(key, Long.MAX_VALUE, Actionable.SIMULATE, source);
        if (available <= 0) {
            return ItemStack.EMPTY;
        }

        if (contents(carried) != null) {
            return ItemStack.EMPTY;
        }

        if (TcRegistry.isPhial(carried)) {
            Holder<IAspect> aspect = AEssentiaKeyType.aspectOf(level, aspectId);
            if (aspect == null) {
                return ItemStack.EMPTY;
            }
            if (available < PHIAL_CAPACITY) {
                tell(player, "thaumicenergisticsce.gui.essentia.phial_needs", PHIAL_CAPACITY, available);
                return ItemStack.EMPTY;
            }
            double cost = extractionCost(key, PHIAL_CAPACITY);
            if (!payExtraction(player, energy, source, cost)) return ItemStack.EMPTY;
            long taken = storage.extract(key, PHIAL_CAPACITY, Actionable.MODULATE, source);
            if (taken < PHIAL_CAPACITY) {
                refundPower(player, energy, source, PowerMultiplier.CONFIG.multiply(cost));
                if (taken > 0) {
                    returnEssentia(player, storage, key, taken, source);
                }
                return ItemStack.EMPTY;
            }
            ItemStack filled = carried.copyWithCount(1);
            filled.getCapability(EssentiaCapabilities.CONTAINER)
                    .setAspects(AspectList.of(new AspectInstance(aspect, PHIAL_CAPACITY)));
            return filled;
        }

        if (carried.getCapability(EssentiaCapabilities.CONTAINER) == null) {
            return ItemStack.EMPTY;
        }
        long wanted = Math.min(available, TcRegistry.capacityOf(carried));
        if (wanted <= 0) return ItemStack.EMPTY;
        double cost = extractionCost(key, wanted);
        if (!payExtraction(player, energy, source, cost)) return ItemStack.EMPTY;
        long taken = storage.extract(key, wanted, Actionable.MODULATE, source);
        refundPower(player, energy, source, PowerMultiplier.CONFIG.multiply(extractionCost(key, wanted - taken)));
        if (taken <= 0) {
            return ItemStack.EMPTY;
        }
        Holder<IAspect> aspect = AEssentiaKeyType.aspectOf(level, aspectId);
        if (aspect == null) {
            refundPower(player, energy, source, PowerMultiplier.CONFIG.multiply(extractionCost(key, taken)));
            returnEssentia(player, storage, key, taken, source);
            return ItemStack.EMPTY;
        }
        ItemStack filled = carried.copyWithCount(1);
        IItemEssentia view = filled.getCapability(EssentiaCapabilities.CONTAINER);
        if (view == null) {
            refundPower(player, energy, source, PowerMultiplier.CONFIG.multiply(extractionCost(key, taken)));
            returnEssentia(player, storage, key, taken, source);
            return ItemStack.EMPTY;
        }
        view.setAspects(AspectList.of(new AspectInstance(aspect, (int) taken)));
        return filled;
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
            ItemStack stack) {
        return EssentiaDeposit.emptyIntoNetwork(storage, energy, source, stack);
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

    static void refundPower(@Nullable Player player, IEnergySource energy, IActionSource source, double refund) {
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
