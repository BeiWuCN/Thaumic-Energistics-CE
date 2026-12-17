package com.beiwu.thaumicenergisticsce.mixin;

import appeng.parts.AEBasePart;
import appeng.util.SettingsFrom;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.TagValueInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.beiwu.thaumicenergisticsce.integration.ae2.bus.EssentiaBusHost;

@Mixin(value = AEBasePart.class, remap = false)
public abstract class BusRecoveryItemMixin {
    // Legacy drops may still carry a recovery buffer. New drops settle it on removal.
    @Inject(method = "importSettings", at = @At("TAIL"))
    private void tce$restoreRecoveryFromItem(SettingsFrom mode, DataComponentMap input, Player player,
            CallbackInfo callback) {
        if (mode == SettingsFrom.DISMANTLE_ITEM && (Object) this instanceof EssentiaBusHost host) {
            var data = input.get(DataComponents.CUSTOM_DATA);
            if (data != null) {
                var part = (AEBasePart) (Object) this;
                host.tce$recoveryBuffer().read(TagValueInput.create(ProblemReporter.DISCARDING,
                        part.getLevel().registryAccess(), data.copyTag()));
            }
        }
    }
}
