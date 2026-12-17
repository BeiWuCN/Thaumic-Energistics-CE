package com.beiwu.thaumicenergisticsce.blockentity.assembler;

import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergisticsce.recipe.arcane.ArcanePatternDetails;
import com.beiwu.thaumicenergisticsce.recipe.arcane.ThEArcanePattern;
import com.beiwu.thaumicenergisticsce.compat.thaumaturge.TcRegistry;

final class AssemblerCraftJob {

    private static final float MIN_CONSUMPTION_MODIFIER = 0.1F;

    private final BlockEntityArcaneAssembler owner;

    AssemblerCraftJob(BlockEntityArcaneAssembler owner) {
        this.owner = owner;
    }

    static List<ItemStack> crystalStacksOf(ThEArcanePattern pattern) {
        List<ItemStack> stacks = new ArrayList<>();
        for (AspectInstance crystal : pattern.crystalItems().entries()) {
            ItemStack stack = TcRegistry.crystalFor(crystal.aspect(), crystal.amount());
            if (!stack.isEmpty()) {
                stacks.add(stack);
            }
        }
        return List.copyOf(stacks);
    }

    public int craftCost(ThEArcanePattern pattern) {
        float modifier = Math.max(1.0F - owner.upgrades.gearDiscount() / 100.0F, MIN_CONSUMPTION_MODIFIER);
        // Primal crystals are charged as their actual elemental types below,
        // rather than being added to a fungible plain-Vis bill.
        return Math.max(0, (int) Math.ceil(pattern.baseVis() * modifier));
    }

    boolean canEverPay(ThEArcanePattern pattern) {
        return craftCost(pattern) <= owner.vis.craftLimit()
                && owner.vis.fits(AssemblerVisSource.requiredOf(pattern));
    }

    void noteRefusal(Component why) {
        if (why.equals(owner.craft.lastRefusal())) {
            return;
        }
        owner.craft.setLastRefusal(why);
    }

    Component cannotPay(ThEArcanePattern pattern) {
        return cannotPay(craftCost(pattern), AssemblerVisSource.requiredOf(pattern));
    }

    Component cannotPay(int price, int[] counts) {
        if (counts != null) {
            for (int i = 0; i < counts.length; i++) {
                int count = counts[i];
                long cost = (long) count * ThEArcanePattern.CRYSTAL_SUBSTITUTE_VIS;
                if (cost > owner.vis.aspectCapacity()) {
                    return AssemblerStatus.refusalReason(AssemblerStatus.REFUSE_ASPECT,
                            "Requires %s %s (capacity: %s)", (int) Math.min(cost, Integer.MAX_VALUE),
                            AssemblerStatus.primalName(i), owner.vis.aspectCapacity());
                }
            }
        }
        return AssemblerStatus.tooExpensive(price, owner.vis.craftLimit());
    }

    @Nullable ThEArcanePattern resolveExternal(IPatternDetails details, List<ItemStack> inputs) {
        if (owner.getLevel() == null) {
            return null;
        }
        List<GenericStack> outputs = details.getOutputs();
        if (outputs.size() != 1 || !(outputs.getFirst().what() instanceof AEItemKey outputKey)) {
            return null;
        }
        long amount = outputs.getFirst().amount();
        if (amount <= 0 || amount > Integer.MAX_VALUE) return null;
        return ThEArcanePattern.fromEncoded(owner.getLevel(), inputs, outputKey.toStack((int) amount));
    }

    @Nullable ThEArcanePattern patternForResult(ItemStack result) {
        if (result.isEmpty()) {
            return null;
        }
        if (owner.patternCache.isStale()) {
            owner.patternCache.rebuild();
        }
        for (IPatternDetails details : owner.patternCache.patterns()) {
            if (details instanceof ArcanePatternDetails arcane
                    && ItemStack.isSameItemSameComponents(arcane.pattern().result(), result)) {
                return arcane.pattern();
            }
        }
        return null;
    }

    boolean beginCraft(ThEArcanePattern pattern) {
        owner.craft.begin(pattern, craftCost(pattern), crystalStacksOf(pattern), AssemblerVisSource.requiredOf(pattern));
        owner.displaySync.refreshDisplaySlots(pattern.result().copy(), pattern.grid());
        owner.setChanged();
        owner.displaySync.markForUpdate();
        ICraftingProvider.requestUpdate(owner.mainNode);
        owner.craftRunner().updateSleepiness();
        return true;
    }


    void recoverInterruptedCraft() {
        if (owner.getLevel() == null || owner.getLevel().isClientSide()) {
            return;
        }
        ItemStack waiting = owner.inventory.getItem(BlockEntityArcaneAssembler.TARGET_SLOT);
        if (!waiting.isEmpty()) {
            owner.craft.setCrafting(true);
            ThEArcanePattern recovered = patternForResult(waiting);
            owner.craft.setCurrentPattern(recovered);
            // Restored price and material costs belong to the accepted job, even if another pattern has the same output.
            owner.craft.clearStall();
        } else {
            owner.craft.setCrafting(false);
            owner.craft.setCraftTicks(0);
            owner.craft.setCraftPrice(0);
            owner.craft.setCraftCrystals(List.of());
            owner.displaySync.clearDisplay(true);
        }
        owner.craftRunner().updateSleepiness();
    }


    private @Nullable Component refusalFor() {
        if (!owner.acceptsPlans()) {
            return AssemblerStatus.refusalReason(AssemblerStatus.REFUSE_BUSY, "it is already holding a craft");
        }
        if (!owner.mainNode.isActive()) {
            return AssemblerStatus.refusalReason(
                    AssemblerStatus.REFUSE_NODE_INACTIVE, "its grid node is not active");
        }
        return null;
    }

    boolean accept(IPatternDetails patternDetails, KeyCounter[] inputHolder) {
        Component refusal = refusalFor();
        if (refusal != null) {
            noteRefusal(refusal);
            return false;
        }
        if (!(patternDetails instanceof ArcanePatternDetails details)) {
            noteRefusal(AssemblerStatus.refusalReason(
                    AssemblerStatus.REFUSE_NOT_ARCANE, "the pattern is not an arcane pattern this machine can read"));
            return false;
        }
        if (!canEverPay(details.pattern())) {
            noteRefusal(cannotPay(details.pattern()));
            return false;
        }
        return acceptDelivered(details.pattern(), delivered(inputHolder));
    }

    private static List<ItemStack> delivered(KeyCounter[] counters) {
        List<ItemStack> stacks = new ArrayList<>();
        for (KeyCounter counter : counters) {
            for (var entry : counter) {
                long count = entry.getLongValue();
                if (count == 0) continue;
                if (!(entry.getKey() instanceof AEItemKey key) || count < 0 || count > Integer.MAX_VALUE) {
                    return List.of();
                }
                stacks.add(key.toStack((int) count));
            }
        }
        return stacks;
    }

    private boolean acceptDelivered(ThEArcanePattern pattern, List<ItemStack> stacks) {
        if (!pattern.acceptsInputs(stacks)) return false;
        owner.craft.heldInputs().clear();
        owner.craft.heldInputs().addAll(stacks);
        return beginCraft(pattern);
    }

    boolean acceptFromMachine(IPatternDetails patternDetails, KeyCounter[] inputs) {
        Component refusal = refusalFor();
        if (refusal != null) {
            noteRefusal(refusal);
            return false;
        }
        if (patternDetails instanceof ArcanePatternDetails details) {
            if (!canEverPay(details.pattern())) {
                noteRefusal(cannotPay(details.pattern()));
                return false;
            }
            return acceptDelivered(details.pattern(), delivered(inputs));
        }
        var stacks = delivered(inputs);
        ThEArcanePattern resolved = resolveExternal(patternDetails, stacks);
        if (resolved == null) {
            noteRefusal(AssemblerStatus.refusalReason(
                    AssemblerStatus.REFUSE_UNRESOLVED, "the pattern does not resolve to an arcane recipe"));
            return false;
        }
        if (!canEverPay(resolved)) {
            noteRefusal(cannotPay(resolved));
            return false;
        }
        return acceptDelivered(resolved, stacks);
    }
}
