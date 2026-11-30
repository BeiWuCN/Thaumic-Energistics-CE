package com.beiwu.thaumicenergistics_ce.part;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.networking.energy.IEnergyService;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.storage.MEStorage;
import org.jspecify.annotations.Nullable;

final class FluxFuel {

    static final double AE_PER_POINT = 100.0;

    private FluxFuel() {}

    static boolean take(
            IEnergyService energy,
            MEStorage storage,
            AEKey auram,
            AEKey ordo,
            IActionSource source,
            int points) {
        double price = AE_PER_POINT * points;
        double paid = energy.extractAEPower(price, Actionable.MODULATE, PowerMultiplier.CONFIG);
        if (paid + 1.0e-6 < price) {
            energy.injectPower(paid, Actionable.MODULATE);
            return false;
        }
        long aura = storage.extract(auram, points, Actionable.MODULATE, source);
        long order = aura == points ? storage.extract(ordo, points, Actionable.MODULATE, source) : 0;
        if (aura != points || order != points) {
            if (aura > 0) {
                storage.insert(auram, aura, Actionable.MODULATE, source);
            }
            if (order > 0) {
                storage.insert(ordo, order, Actionable.MODULATE, source);
            }
            energy.injectPower(paid, Actionable.MODULATE);
            return false;
        }
        return true;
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
        boolean fuel = storage.extract(auram, points, Actionable.SIMULATE, source) >= points
                && storage.extract(ordo, points, Actionable.SIMULATE, source) >= points;
        return fuel ? null : FluxWait.LOW_ESSENTIA;
    }
}
