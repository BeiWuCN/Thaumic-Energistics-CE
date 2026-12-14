package com.beiwu.thaumicenergistics_ce.part;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.networking.energy.IEnergyService;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.storage.MEStorage;
import com.beiwu.thaumicenergistics_ce.integration.ae2.bus.EssentiaBusActionSource;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

/** AE 先于燃料被取走，任一步失败即交还；不完整的支付买不到东西。 */
final class FluxFuel {

    // TECE 定的费率 100 AE 一点：设计没有规定一点的价钱。
    static final double AE_PER_POINT = 100.0;

    private FluxFuel() {}

    static boolean take(
            ServerLevel level,
            BlockPos pos,
            IEnergyService energy,
            MEStorage storage,
            AEKey auram,
            AEKey ordo,
            IActionSource source,
            int points) {
        if (!hasFuel(storage, auram, ordo, source, points)) {
            return false;
        }
        double price = AE_PER_POINT * points;
        double paid = energy.extractAEPower(price, Actionable.MODULATE, PowerMultiplier.CONFIG);
        if (paid + 1.0e-6 < price) {
            energy.injectPower(PowerMultiplier.CONFIG.multiply(paid), Actionable.MODULATE);
            return false;
        }
        long aus = storage.extract(auram, points, Actionable.MODULATE, new EssentiaBusActionSource(source));
        long ordos = storage.extract(ordo, points, Actionable.MODULATE, new EssentiaBusActionSource(source));
        if (aus < points || ordos < points) {
            // 差一点也不成交：两种源质按实际抽到的量放回，电也退。只退整额会吞掉差额。
            returnFuel(level, pos, storage, auram, aus, source);
            returnFuel(level, pos, storage, ordo, ordos, source);
            energy.injectPower(PowerMultiplier.CONFIG.multiply(paid), Actionable.MODULATE);
            return false;
        }
        return true;
    }

    private static void returnFuel(ServerLevel level, BlockPos pos, MEStorage storage, AEKey key,
            long amount, IActionSource source) {
        if (amount <= 0) {
            return;
        }
        long returned = storage.insert(key, amount, Actionable.MODULATE, new EssentiaBusActionSource(source));
        if (returned < amount) {
            var drops = new ArrayList<ItemStack>();
            key.addDrops(amount - returned, drops, level, pos);
            for (var stack : drops) {
                Block.popResource(level, pos, stack);
            }
        }
    }

    static @Nullable FluxWait shortOf(
            IEnergyService energy,
            MEStorage storage,
            AEKey auram,
            AEKey ordo,
            IActionSource source,
            int points) {
        double price = AE_PER_POINT * points;
        double affordable = energy.extractAEPower(price, Actionable.SIMULATE, PowerMultiplier.CONFIG);
        if (affordable + 1.0e-6 < price) {
            return FluxWait.NO_ENERGY;
        }
        return hasFuel(storage, auram, ordo, source, points) ? null : FluxWait.LOW_ESSENTIA;
    }

    private static boolean hasFuel(MEStorage storage, AEKey auram, AEKey ordo, IActionSource source, int points) {
        return storage.extract(auram, points, Actionable.SIMULATE, source) >= points
                && storage.extract(ordo, points, Actionable.SIMULATE, source) >= points;
    }
}
