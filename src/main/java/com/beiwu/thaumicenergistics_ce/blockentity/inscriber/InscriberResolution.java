package com.beiwu.thaumicenergistics_ce.blockentity.inscriber;

import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import static com.beiwu.thaumicenergistics_ce.blockentity.inscriber.BlockEntityKnowledgeInscriber.STATUS_ACTIONABLE;
import static com.beiwu.thaumicenergistics_ce.blockentity.inscriber.BlockEntityKnowledgeInscriber.STATUS_ALREADY_STORED;
import static com.beiwu.thaumicenergistics_ce.blockentity.inscriber.BlockEntityKnowledgeInscriber.STATUS_CORE_FULL;
import static com.beiwu.thaumicenergistics_ce.blockentity.inscriber.BlockEntityKnowledgeInscriber.STATUS_ENCODED;
import static com.beiwu.thaumicenergistics_ce.blockentity.inscriber.BlockEntityKnowledgeInscriber.STATUS_NO_RECIPE;
import static com.beiwu.thaumicenergistics_ce.blockentity.inscriber.BlockEntityKnowledgeInscriber.STATUS_READY;
import static com.beiwu.thaumicenergistics_ce.blockentity.inscriber.BlockEntityKnowledgeInscriber.STATUS_RESEARCH_LOCKED;

import com.leclowndu93150.thaumaturge.api.recipe.ResearchGate;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergistics_ce.recipe.arcane.ThEArcanePattern;
import com.beiwu.thaumicenergistics_ce.inventory.HandlerKnowledgeCore;

final class InscriberResolution {

    private final BlockEntityKnowledgeInscriber inscriber;
    private final InscriberInventory inventory;

    private boolean dirty = true;
    private @Nullable ThEArcanePattern pattern;
    private int status = STATUS_READY;
    private int lastResult = STATUS_READY;

    InscriberResolution(BlockEntityKnowledgeInscriber inscriber, InscriberInventory inventory) {
        this.inscriber = inscriber;
        this.inventory = inventory;
    }

    void markDirty() {
        dirty = true;
    }

    int status() {
        if (inscriber.getLevel() == null) {
            return STATUS_READY;
        }
        refresh();
        return status;
    }

    void refresh() {
        Level level = inscriber.getLevel();
        if (level == null || level.isClientSide() || !dirty) {
            return;
        }
        dirty = false;
        recompute();
    }

    boolean canStore() {
        return status() == STATUS_ACTIONABLE;
    }

    @Nullable ThEArcanePattern pattern() {
        if (inscriber.getLevel() == null) {
            return null;
        }
        refresh();
        return pattern;
    }

    int save(@Nullable Player player) {
        lastResult = status();
        dirty = true;
        refresh();
        ThEArcanePattern resolved = pattern();
        if (resolved == null) {
            return lastResult = STATUS_NO_RECIPE;
        }
        HandlerKnowledgeCore core = core();
        if (core == null) {
            return lastResult;
        }
        if (player != null && !passesResearch(player, resolved)) {
            return lastResult = STATUS_RESEARCH_LOCKED;
        }
        resolved = resolved.withSubstitution(inscriber.substitution(), inventory.cells());
        if (!core.store(resolved)) {
            return lastResult = STATUS_CORE_FULL;
        }
        dirty = true;
        inventory.clear();
        return lastResult = STATUS_ENCODED;
    }

    int deleteStored(@Nullable Player player) {
        HandlerKnowledgeCore core = core();
        if (core == null) {
            return lastResult = status();
        }
        ThEArcanePattern resolved = pattern();
        if (resolved == null) {
            return lastResult = status();
        }
        if (!core.removeByResult(resolved.result())) {
            return lastResult = status();
        }
        dirty = true;
        return lastResult = status();
    }

    int lastResult() {
        return lastResult;
    }

    boolean canStore(Player player) {
        dirty = true;
        refresh();
        ThEArcanePattern resolved = pattern();
        return resolved == null || passesResearch(player, resolved);
    }

    List<ItemStack> storedOutputs() {
        if (inscriber.getLevel() == null) {
            return List.of();
        }
        HandlerKnowledgeCore core = core();
        return core == null ? List.of() : core.storedOutputs();
    }

    void writeTo(ValueOutput output) {
        output.putInt("LastResult", lastResult);
    }

    void readFrom(ValueInput input) {
        lastResult = input.getIntOr("LastResult", 0);
    }

    private void recompute() {
        pattern = null;
        status = STATUS_READY;
        Level level = inscriber.getLevel();
        if (level == null) {
            return;
        }
        List<ItemStack> cells = inventory.cells();
        if (ThEArcanePattern.isGridEmpty(cells)) {
            return;
        }
        ThEArcanePattern resolved = ThEArcanePattern.resolveGrid(level, cells);
        if (resolved == null) {
            status = STATUS_NO_RECIPE;
            return;
        }
        pattern = resolved;
        HandlerKnowledgeCore core = core();
        if (core == null) {
            return;
        }
        if (core.patternFor(resolved.result()) != null) {
            status = STATUS_ALREADY_STORED;
            return;
        }
        if (!core.hasRoom()) {
            status = STATUS_CORE_FULL;
            return;
        }
        status = STATUS_ACTIONABLE;
    }

    private @Nullable HandlerKnowledgeCore core() {
        Level level = inscriber.getLevel();
        if (level == null) {
            return null;
        }
        return HandlerKnowledgeCore.of(inventory.coreStack(), level.registryAccess());
    }

    private boolean passesResearch(Player player, ThEArcanePattern resolved) {
        return resolved.gate().map(gate -> ResearchGate.passes(player, gate)).orElse(true);
    }
}
