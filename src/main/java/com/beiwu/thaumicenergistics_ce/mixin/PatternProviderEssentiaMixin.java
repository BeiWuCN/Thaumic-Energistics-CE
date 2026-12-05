package com.beiwu.thaumicenergistics_ce.mixin;
import com.beiwu.thaumicenergistics_ce.config.ThEConfig;

import appeng.api.config.Actionable;
import appeng.api.inventories.InternalInventory;
import appeng.api.networking.IManagedGridNode;
import appeng.api.stacks.GenericStack;
import com.beiwu.thaumicenergistics_ce.blockentity.assembler.AssemblerCraftRequests;
import com.beiwu.thaumicenergistics_ce.integration.ae2.EssentiaRefundSource;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.KeyCounter;
import appeng.api.crafting.IPatternDetails;
import appeng.helpers.patternprovider.PatternProviderLogic;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import appeng.helpers.patternprovider.PatternProviderTarget;
import appeng.util.inv.AppEngInternalInventory;
import appeng.util.inv.filter.IAEItemFilter;
import java.util.List;
import com.beiwu.thaumicenergistics_ce.integration.ae2.patternprovider.EssentiaProviderReturn;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.HolderLookup;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import com.beiwu.thaumicenergistics_ce.integration.ae2.AEssentiaKey;
import com.beiwu.thaumicenergistics_ce.integration.ae2.patternprovider.EssentiaPatternProvider;
import com.beiwu.thaumicenergistics_ce.integration.ae2.patternprovider.EssentiaProviderTarget;
import com.beiwu.thaumicenergistics_ce.registry.TECEItems;

@Mixin(value = PatternProviderLogic.class, remap = false)
public abstract class PatternProviderEssentiaMixin implements EssentiaPatternProvider {
    @Shadow @Final private PatternProviderLogicHost host;
    @Shadow @Final private IManagedGridNode mainNode;
    @Shadow @Final private List<GenericStack> sendList;
    @Shadow private Direction sendDirection;
    @Unique private @Nullable UUID tce$sendRequest;
    @Shadow @Final private IActionSource actionSource;
    @Shadow @Final private appeng.helpers.patternprovider.PatternProviderReturnInventory returnInv;
    @Unique private AppEngInternalInventory tce$card;
    @Unique private com.beiwu.thaumicenergistics_ce.integration.ae2.patternprovider.EssentiaProviderReturn tce$return;

    @Inject(method = "<init>(Lappeng/api/networking/IManagedGridNode;Lappeng/helpers/patternprovider/PatternProviderLogicHost;I)V",
            at = @At("TAIL"))
    private void tce$initialize(appeng.api.networking.IManagedGridNode node, PatternProviderLogicHost host,
            int slots, CallbackInfo ci) {
        var returnGate = (com.beiwu.thaumicenergistics_ce.integration.ae2.patternprovider.EssentiaReturnGate)
                returnInv;
        returnGate.setEssentiaGate(this::essentiaEnabled);
        returnGate.setEssentiaChangeListener(() ->
                ((com.beiwu.thaumicenergistics_ce.integration.ae2.patternprovider.EssentiaProviderReturn)
                        essentiaReturnStorage()).inventoryChanged());
    }

    @Override
    public appeng.helpers.externalstorage.GenericStackInv essentiaBuffer() {
        return ((PatternProviderLogic) (Object) this).getReturnInv();
    }

    @Override
    public com.leclowndu93150.thaumaturge.api.essentia.IEssentiaStorage essentiaReturnStorage() {
        if (tce$return == null) tce$return = new com.beiwu.thaumicenergistics_ce.integration.ae2.patternprovider.EssentiaProviderReturn(
                this);
        return tce$return;
    }

    @Override
    public InternalInventory essentiaCardInventory() {
        if (tce$card == null) {
            tce$card = new AppEngInternalInventory((PatternProviderLogic) (Object) this, 1, 1);
            tce$card.setFilter(new IAEItemFilter() {
                @Override
                public boolean allowInsert(InternalInventory inventory, int slot, ItemStack stack) {
                    return essentiaSupportEnabled() && stack.is(TECEItems.ESSENTIA_ACCESS_CARD.get());
                }
            });
        }
        return tce$card;
    }

    @Override
    public boolean essentiaSupportEnabled() {
        var icon = host.getTerminalIcon();
        if (icon == null) return false;
        var namespace = host instanceof appeng.parts.AEBasePart
                ? net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(icon.getItem()).getNamespace()
                : net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(
                        host.getBlockEntity().getBlockState().getBlock()).getNamespace();
        return switch (namespace) {
            case "ae2" -> com.beiwu.thaumicenergistics_ce.config.ThEConfig.PATTERN_PROVIDER_AE2.get();
            case "extendedae" -> com.beiwu.thaumicenergistics_ce.config.ThEConfig.PATTERN_PROVIDER_EXTENDED_AE.get();
            case "extendedae_plus" -> com.beiwu.thaumicenergistics_ce.config.ThEConfig.PATTERN_PROVIDER_EXTENDED_AE_PLUS.get();
            case "advanced_ae" -> com.beiwu.thaumicenergistics_ce.config.ThEConfig.PATTERN_PROVIDER_ADVANCED_AE.get();
            case "ae2lt" -> com.beiwu.thaumicenergistics_ce.config.ThEConfig.PATTERN_PROVIDER_LIGHTNING.get();
            default -> false;
        };
    }

    @Override
    public boolean essentiaEnabled() {
        if (!essentiaSupportEnabled()) return false;
        var be = host.getBlockEntity();
        if (be == null || be.isRemoved()) return false;
        if (host instanceof appeng.parts.AEBasePart part
                && (part.getHost() == null || part.getHost().getPart(part.getSide()) != part)) return false;
        return essentiaCardInventory().getStackInSlot(0).is(TECEItems.ESSENTIA_ACCESS_CARD.get());
    }

    @Inject(method = "writeToNBT", at = @At("TAIL"))
    private void tce$save(CompoundTag output, HolderLookup.Provider registries, CallbackInfo ci) {
        ((AppEngInternalInventory) essentiaCardInventory()).writeToNBT(output, "tceEssentiaCard", registries);
        if (tce$sendRequest != null) {
            output.putUUID("teceSendRequest", tce$sendRequest);
        }
    }

    @Inject(method = "readFromNBT", at = @At("TAIL"))
    private void tce$load(CompoundTag input, HolderLookup.Provider registries, CallbackInfo ci) {
        ((AppEngInternalInventory) essentiaCardInventory()).readFromNBT(input, "tceEssentiaCard", registries);
        tce$sendRequest = input.hasUUID("teceSendRequest") ? input.getUUID("teceSendRequest") : null;
    }

    @Inject(method = "addDrops", at = @At("TAIL"))
    private void tce$drop(List<ItemStack> drops, CallbackInfo ci) {
        var card = essentiaCardInventory().getStackInSlot(0);
        if (!card.isEmpty()) drops.add(card.copy());
    }

    @Inject(method = "clearContent", at = @At("TAIL"))
    private void tce$clear(CallbackInfo ci) {
        tce$releaseSendRequest();
        essentiaCardInventory().clear();
    }

    @Inject(method = "pushPattern", at = @At("HEAD"), cancellable = true)
    private void tce$gate(IPatternDetails pattern, KeyCounter[] inputs, CallbackInfoReturnable<Boolean> cir) {
        if (!essentiaEnabled()) {
            for (var input : inputs) for (var entry : input) {
                if (entry.getKey() instanceof AEssentiaKey) { cir.setReturnValue(false); return; }
            }
        }
    }

    @Inject(method = "pushPattern", at = @At("RETURN"))
    private void tce$trackSendRequest(IPatternDetails pattern, KeyCounter[] inputs,
            CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() || sendList.isEmpty() || tce$sendRequest != null
                || !(host.getBlockEntity().getLevel() instanceof ServerLevel level)) {
            return;
        }
        for (var input : inputs) {
            for (var entry : input) {
                if (entry.getKey() instanceof AEssentiaKey) {
                    tce$sendRequest = AssemblerCraftRequests.accepted(level);
                    if (tce$sendRequest != null) {
                        host.saveChanges();
                    }
                    return;
                }
            }
        }
    }

    @Inject(method = "sendStacksOut", at = @At("HEAD"), cancellable = true)
    private void tce$refundCanceledSend(CallbackInfoReturnable<Boolean> cir) {
        if (tce$sendRequest == null || !(host.getBlockEntity().getLevel() instanceof ServerLevel level)
                || !AssemblerCraftRequests.isCanceled(level, tce$sendRequest)) {
            return;
        }
        var grid = mainNode.getGrid();
        if (!mainNode.isActive() || grid == null) {
            cir.setReturnValue(false);
            return;
        }
        var storage = grid.getStorageService().getInventory();
        var source = new EssentiaRefundSource(actionSource);
        boolean moved = false;
        var stacks = sendList.listIterator();
        while (stacks.hasNext()) {
            var stack = stacks.next();
            long accepted = storage.insert(stack.what(), stack.amount(), Actionable.MODULATE, source);
            if (accepted == stack.amount()) {
                stacks.remove();
            } else if (accepted > 0) {
                stacks.set(new GenericStack(stack.what(), stack.amount() - accepted));
            }
            moved |= accepted > 0;
        }
        if (sendList.isEmpty()) {
            sendDirection = null;
            tce$releaseSendRequest();
        }
        if (moved) {
            host.saveChanges();
        }
        cir.setReturnValue(moved);
    }

    @Inject(method = "sendStacksOut", at = @At("RETURN"))
    private void tce$releaseDeliveredSend(CallbackInfoReturnable<Boolean> cir) {
        if (tce$sendRequest != null && sendList.isEmpty()) {
            tce$releaseSendRequest();
            host.saveChanges();
        }
    }

    @Unique
    private void tce$releaseSendRequest() {
        if (tce$sendRequest != null && host.getBlockEntity().getLevel() instanceof ServerLevel level) {
            AssemblerCraftRequests.released(level, tce$sendRequest);
            tce$sendRequest = null;
        }
    }

    @Inject(method = "findAdapter", at = @At("RETURN"), cancellable = true)
    private void tce$target(Direction side, CallbackInfoReturnable<PatternProviderTarget> cir) {
        var be = host.getBlockEntity();
        cir.setReturnValue(new EssentiaProviderTarget(cir.getReturnValue(), be.getLevel(),
                be.getBlockPos().relative(side), side.getOpposite(), actionSource, this::essentiaEnabled));
    }
}
