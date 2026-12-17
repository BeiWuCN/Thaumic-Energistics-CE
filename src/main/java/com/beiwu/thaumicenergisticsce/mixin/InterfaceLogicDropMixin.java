package com.beiwu.thaumicenergisticsce.mixin;

import appeng.api.networking.IGridNode;
import appeng.api.networking.security.IActionSource;
import appeng.helpers.InterfaceLogicHost;
import appeng.helpers.InterfaceLogic;
import appeng.util.ConfigInventory;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.beiwu.thaumicenergisticsce.integration.ae2.EssentiaRemoval;

@Mixin(InterfaceLogic.class)
public abstract class InterfaceLogicDropMixin {

    @Shadow
    @Final
    private ConfigInventory storage;

    @Shadow
    @Final
    protected InterfaceLogicHost host;

    @Shadow
    public abstract IGridNode getActionableNode();

    @Inject(method = "addDrops(Ljava/util/List;)V", at = @At("HEAD"))
    private void tce$rescueEssentiaFromDrops(List<ItemStack> drops, CallbackInfo callback) {
        EssentiaRemoval.drain(host.getBlockEntity(), getActionableNode(), tce$source(), storage, null);
    }

    @Unique
    private IActionSource tce$source() {
        return IActionSource.ofMachine(this::getActionableNode);
    }
}
