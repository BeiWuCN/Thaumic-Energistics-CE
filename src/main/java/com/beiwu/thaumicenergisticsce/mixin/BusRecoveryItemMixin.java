package com.beiwu.thaumicenergisticsce.mixin;

import appeng.parts.AEBasePart;
import appeng.util.SettingsFrom;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.beiwu.thaumicenergisticsce.integration.ae2.bus.EssentiaBusHost;

@Mixin(value = AEBasePart.class, remap = false)
public abstract class BusRecoveryItemMixin {
    // Legacy drops may still carry a recovery buffer. New drops settle it on removal.
    @Inject(method = "importSettings", at = @At("TAIL"))
    private void tce$load(SettingsFrom mode, DataComponentMap input, Player player, CallbackInfo ci) {
        if (mode == SettingsFrom.DISMANTLE_ITEM && (Object) this instanceof EssentiaBusHost host) {
            var data = input.get(DataComponents.CUSTOM_DATA);
            if (data != null) host.tce$recoveryBuffer().read(data.copyTag(), player.registryAccess());
        }
    }
}
