package com.beiwu.thaumicenergisticsce.mixin;

import com.beiwu.thaumicenergisticsce.integration.ae2.EssentiaRemoval;

import appeng.api.inventories.InternalInventory;
import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.KeyCounter;
import appeng.blockentity.grid.AENetworkedBlockEntity;
import appeng.helpers.externalstorage.GenericStackInv;
import appeng.api.upgrades.IUpgradeInventory;
import appeng.api.upgrades.UpgradeInventories;
import appeng.util.inv.InternalInventoryHost;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaStorage;
import java.util.List;
import com.beiwu.thaumicenergisticsce.integration.ae2.patternprovider.EssentiaProviderReturn;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.HolderLookup;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.beiwu.thaumicenergisticsce.config.ThEConfig;
import com.beiwu.thaumicenergisticsce.integration.ae2.AEssentiaKey;
import com.beiwu.thaumicenergisticsce.integration.ae2.patternprovider.*;
import com.beiwu.thaumicenergisticsce.integration.ae2.patternprovider.EssentiaReturnGate;
import com.beiwu.thaumicenergisticsce.registry.TECEItems;

@Pseudo
@Mixin(targets = "com.moakiee.ae2lt.blockentity.PigmeePatternProviderBlockEntity", remap = false)
public abstract class PigmeeProviderEssentiaMixin extends AENetworkedBlockEntity
        implements EssentiaPatternProvider, InternalInventoryHost {
    @Unique private IUpgradeInventory tce$card;
    @Unique private GenericStackInv tce$buffer;
    @Unique private EssentiaProviderReturn tce$return;
    @Unique private boolean tce$bufferReady;

    protected PigmeeProviderEssentiaMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void tce$initialize(CallbackInfo ci) {
        // 反射拿不到就关掉整个功能：方块实体构造期抛异常等于这个方块放不下去、存档加载即崩。
        try {
            Object inventory = getClass().getMethod("getReturnInventory").invoke(this);
            if (inventory instanceof GenericStackInv buffer) {
                tce$buffer = buffer;
            }
        } catch (ReflectiveOperationException | RuntimeException unavailable) {
            tce$buffer = null;
        }
        tce$bufferReady = tce$buffer instanceof EssentiaReturnGate;
        if (!tce$bufferReady) {
            return;
        }
        var gate = (EssentiaReturnGate) tce$buffer;
        gate.setEssentiaGate(this::essentiaEnabled);
        gate.setEssentiaChangeListener(() -> ((EssentiaProviderReturn) essentiaReturnStorage()).inventoryChanged());
    }
    @Override public GenericStackInv essentiaBuffer() { return tce$buffer; }
    @Override public boolean essentiaSupportEnabled() {
        return tce$bufferReady && ThEConfig.PATTERN_PROVIDER_LIGHTNING.get();
    }
    @Override public boolean essentiaEnabled() {
        return !isRemoved() && essentiaSupportEnabled()
                && essentiaCardInventory().getStackInSlot(0).is(TECEItems.ESSENTIA_ACCESS_CARD.get());
    }
    @Override public InternalInventory essentiaCardInventory() {
        if (tce$card == null) {
            tce$card = UpgradeInventories.forMachine(appeng.core.definitions.AEParts.PATTERN_PROVIDER,
                    1, this::setChanged);
        }
        return tce$card;
    }
    @Override public IEssentiaStorage essentiaReturnStorage() {
        if (tce$return == null) tce$return = new EssentiaProviderReturn(this);
        return tce$return;
    }
    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void tce$save(CompoundTag output, HolderLookup.Provider registries, CallbackInfo ci) {
        ((IUpgradeInventory) essentiaCardInventory()).writeToNBT(output, "tceEssentiaCard", registries);
    }
    @Inject(method = "loadTag", at = @At("TAIL"))
    private void tce$load(CompoundTag input, HolderLookup.Provider registries, CallbackInfo ci) {
        ((IUpgradeInventory) essentiaCardInventory()).readFromNBT(input, "tceEssentiaCard", registries);
    }
    @Inject(method = "addAdditionalDrops", at = @At("HEAD"))
    private void tce$drop(Level level, BlockPos pos, List<ItemStack> drops, CallbackInfo ci) {
        EssentiaRemoval.drain(this, getMainNode().getNode(), appeng.api.networking.security.IActionSource.ofMachine(this),
                essentiaBuffer(), null);
        var card = essentiaCardInventory().getStackInSlot(0);
        if (!card.isEmpty()) drops.add(card.copy());
    }
    @Inject(method = "clearContent", at = @At("TAIL"))
    private void tce$clear(CallbackInfo ci) { essentiaCardInventory().clear(); }
    @Inject(method = "pushPattern", at = @At("HEAD"), cancellable = true)
    private void tce$gate(IPatternDetails details, KeyCounter[] inputs, CallbackInfoReturnable<Boolean> cir) {
        if (essentiaEnabled()) return;
        for (var input : inputs) for (var entry : input) {
            if (entry.getKey() instanceof AEssentiaKey) { cir.setReturnValue(false); return; }
        }
    }
}
