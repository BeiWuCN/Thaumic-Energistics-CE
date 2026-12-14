package com.beiwu.thaumicenergistics_ce.mixin;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.storage.MEStorage;
import appeng.me.storage.NetworkStorage;
import com.beiwu.thaumicenergistics_ce.integration.ae2.bus.EssentiaBusActionSource;
import com.beiwu.thaumicenergistics_ce.util.ThELog;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = NetworkStorage.class, remap = false)
public abstract class EssentiaBusNetworkStorageMixin {
    @WrapOperation(method = "insert", at = @At(value = "INVOKE",
            target = "Lappeng/api/storage/MEStorage;insert(Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J"))
    private long tece$insertIntoMount(MEStorage mount, AEKey key, long amount, Actionable mode,
            IActionSource source, Operation<Long> original) {
        return tece$transfer(mount, key, amount, mode, source, original);
    }

    @WrapOperation(method = "extract", at = @At(value = "INVOKE",
            target = "Lappeng/api/storage/MEStorage;extract(Lappeng/api/stacks/AEKey;JLappeng/api/config/Actionable;Lappeng/api/networking/security/IActionSource;)J"))
    private long tece$extractFromMount(MEStorage mount, AEKey key, long amount, Actionable mode,
            IActionSource source, Operation<Long> original) {
        return tece$transfer(mount, key, amount, mode, source, original);
    }

    @org.spongepowered.asm.mixin.Unique
    private static long tece$transfer(MEStorage mount, AEKey key, long amount, Actionable mode,
            IActionSource source, Operation<Long> original) {
        if (!(source instanceof EssentiaBusActionSource busSource)) {
            return original.call(mount, key, amount, mode, source);
        }
        try {
            return original.call(mount, key, amount, mode, busSource.delegate());
        } catch (RuntimeException failure) {
            // Let NetworkStorage return the totals reported by the other mounts.
            busSource.logFailure(mount, key, failure);
            return 0;
        }
    }
}

