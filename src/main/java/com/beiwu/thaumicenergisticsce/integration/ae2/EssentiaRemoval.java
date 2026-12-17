package com.beiwu.thaumicenergisticsce.integration.ae2;

import appeng.api.config.Actionable;
import appeng.api.networking.IGridNode;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.GenericStack;
import appeng.helpers.externalstorage.GenericStackInv;
import com.beiwu.thaumicenergisticsce.compat.thaumaturge.TcAura;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

/** Only actual removal may consume buffered essentia. Never run this when saving settings. */
public final class EssentiaRemoval {
    private EssentiaRemoval() {}

    public static void release(BlockEntity host, @Nullable IGridNode node, IActionSource source,
            AEssentiaKey key, long amount) {
        if (!(host.getLevel() instanceof ServerLevel level) || amount <= 0) return;
        long returned = 0;
        if (node != null && node.isActive()) {
            returned = node.getGrid().getStorageService().getInventory()
                    .insert(key, amount, Actionable.MODULATE, new EssentiaRefundSource(source));
        }
        TcAura.spillEssentia(level, host.getBlockPos(), amount - returned);
    }

    public static void drain(BlockEntity host, @Nullable IGridNode node, IActionSource source,
            @Nullable GenericStackInv inventory, @Nullable List<GenericStack> outgoing) {
        if (host == null || !(host.getLevel() instanceof ServerLevel)) return;
        if (outgoing != null) {
            var entries = outgoing.iterator();
            while (entries.hasNext()) {
                var stack = entries.next();
                if (stack.what() instanceof AEssentiaKey key) {
                    entries.remove();
                    release(host, node, source, key, stack.amount());
                }
            }
        }
        if (inventory == null) return;
        for (int slot = 0; slot < inventory.size(); slot++) {
            var stack = inventory.getStack(slot);
            if (stack != null && stack.what() instanceof AEssentiaKey key) {
                inventory.setStack(slot, null);
                release(host, node, source, key, stack.amount());
            }
        }
    }
}
