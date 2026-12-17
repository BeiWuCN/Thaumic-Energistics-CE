package com.beiwu.thaumicenergisticsce.blockentity.alchemyprovider;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.networking.energy.IEnergyService;
import java.util.function.Supplier;

import static com.beiwu.thaumicenergisticsce.blockentity.alchemyprovider.BlockEntityAlchemyProvider.AE_CACHE;
import static com.beiwu.thaumicenergisticsce.blockentity.alchemyprovider.BlockEntityAlchemyProvider.AE_PER_ESSENTIA;

final class WirelessLinkEnergy {
    private final Supplier<IEnergyService> network;
    private final Runnable changed;
    private double cacheAE;
    private double pendingRefund;

    WirelessLinkEnergy(Supplier<IEnergyService> network, Runnable changed) {
        this.network = network;
        this.changed = changed;
    }

    double cached() {
        return cacheAE;
    }

    double pendingRefund() {
        return pendingRefund;
    }

    void restore(double cache, double refund) {
        cacheAE = cache;
        pendingRefund = Math.max(0, refund);
    }

    void tick() {
        if (pendingRefund > 0) {
            double before = pendingRefund;
            retryRefund();
            if (before != pendingRefund) changed.run();
        }
        if (cacheAE >= AE_CACHE) return;
        var energy = network.get();
        if (energy == null) return;
        double added = energy.extractAEPower(AE_CACHE - cacheAE, Actionable.MODULATE, PowerMultiplier.CONFIG);
        if (added > 0) {
            cacheAE += added;
            changed.run();
        }
    }

    int charge(int units) {
        IEnergyService energy = network.get();
        if (energy == null) {
            return 0;
        }
        double before = cacheAE;
        int paid = 0;
        while (paid < units) {
            double offered = energy.extractAEPower(AE_PER_ESSENTIA, Actionable.SIMULATE,
                    PowerMultiplier.CONFIG);
            double shortfall = AE_PER_ESSENTIA - offered;
            if (shortfall > cacheAE) {
                break;
            }
            if (offered > 0) {
                double extracted = energy.extractAEPower(offered, Actionable.MODULATE, PowerMultiplier.CONFIG);
                shortfall = AE_PER_ESSENTIA - extracted;
                if (shortfall > cacheAE) {
                    pendingRefund += PowerMultiplier.CONFIG.multiply(extracted);
                    retryRefund();
                    changed.run();
                    break;
                }
            }
            cacheAE -= shortfall;
            paid++;
        }
        if (before != cacheAE) changed.run();
        return paid;
    }

    void refund(int units) {
        if (units <= 0) return;
        pendingRefund += PowerMultiplier.CONFIG.multiply(units * AE_PER_ESSENTIA);
        retryRefund();
        changed.run();
    }

    private void retryRefund() {
        if (pendingRefund <= 0) return;
        // 缓存按倍率换算前的AE计量，待退款按电网实际扣款计量。
        double retained = Math.min(Math.max(0, AE_CACHE - cacheAE), PowerMultiplier.CONFIG.divide(pendingRefund));
        cacheAE += retained;
        pendingRefund -= PowerMultiplier.CONFIG.multiply(retained);
        var energy = network.get();
        if (energy != null && pendingRefund > 0) {
            pendingRefund = energy.injectPower(pendingRefund, Actionable.MODULATE);
        }
    }
}
