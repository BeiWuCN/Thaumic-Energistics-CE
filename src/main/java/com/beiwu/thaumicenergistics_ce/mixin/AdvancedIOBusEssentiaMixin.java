package com.beiwu.thaumicenergistics_ce.mixin;

import appeng.api.behaviors.StackImportStrategy;
import appeng.api.util.KeyTypeSelection;
import com.beiwu.thaumicenergistics_ce.integration.ae2.AEssentiaKeyType;
import com.beiwu.thaumicenergistics_ce.integration.ae2.bus.EssentiaBusAccess;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.pedroksl.advanced_ae.common.parts.AdvancedIOBusPart", remap = false)
public abstract class AdvancedIOBusEssentiaMixin {
    @Shadow @Final private KeyTypeSelection keyTypeSelection;

    @Inject(method = "getImportStrategy", at = @At("HEAD"))
    private void tece$enableSourceKeyType(CallbackInfoReturnable<StackImportStrategy> callback) {
        keyTypeSelection.setEnabled(AEssentiaKeyType.INSTANCE, EssentiaBusAccess.enabled(this));
    }
}

