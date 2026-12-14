package com.beiwu.thaumicenergistics_ce.mixin;

import appeng.api.stacks.AEKey;
import com.beiwu.thaumicenergistics_ce.integration.ae2.AEssentiaKey;
import com.beiwu.thaumicenergistics_ce.integration.ae2.bus.EssentiaBusAccess;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = {
        "net.pedroksl.advanced_ae.common.parts.StockExportBusPart",
        "net.pedroksl.advanced_ae.common.parts.AdvancedIOBusPart"
}, remap = false)
public abstract class AdvancedStockBusEssentiaMixin {
    @WrapOperation(method = {"doBusWork", "attemptCrafting"}, at = @At(value = "INVOKE",
            target = "Lappeng/api/stacks/AEKey;getAmountPerOperation()I"), require = 0)
    private int tece$useEssentiaOperations(AEKey key, Operation<Integer> original) {
        return key instanceof AEssentiaKey ? EssentiaBusAccess.AMOUNT_PER_OPERATION : original.call(key);
    }
}

