package com.beiwu.thaumicenergistics_ce.menu;

import appeng.api.inventories.InternalInventory;
import appeng.api.networking.IGrid;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergistics_ce.blockentity.assembler.BlockEntityArcaneAssembler;
import com.beiwu.thaumicenergistics_ce.compat.thaumaturge.TcAura;
import com.beiwu.thaumicenergistics_ce.item.ItemVisConnectionCard;
import com.beiwu.thaumicenergistics_ce.part.PartArcaneCraftingTerminal;

/** Tracks recipe refresh inputs independently of menu slots. */
final class ArcaneTerminalRuntime {

    int availableAura(Player player, boolean wireless, @Nullable PartArcaneCraftingTerminal part) {
        if (wireless) return (int) Math.max(0, TcAura.vis(player.level(), player.blockPosition()));
        return part == null || part.getBlockEntity() == null ? 0
                : (int) Math.max(0, TcAura.vis(part.getLevel(), part.getBlockEntity().getBlockPos()));
    }

    int inputSignature(Player player, @Nullable IGrid network, InternalInventory grid, InternalInventory crystals,
            InternalInventory wand, ItemStack card, int availableAura) {
        int hash = 1;
        for (int i = 0; i < PartArcaneCraftingTerminal.GRID_SIZE; i++) {
            hash = 31 * hash + StackSignatures.of(grid.getStackInSlot(i));
        }
        for (int i = 0; i < PartArcaneCraftingTerminal.CRYSTAL_SLOTS; i++) {
            hash = 31 * hash + StackSignatures.of(crystals.getStackInSlot(i));
        }
        hash = 31 * hash + StackSignatures.of(card);
        hash = 31 * hash + availableAura;
        // 卡上记的是频率，换接口、搬接口都会换来另一个可用的出口，签名要跟着变。
        if (network != null && !player.level().isClientSide()) {
            var relay = ItemVisConnectionCard.resolve(network, card);
            long relayVis = 0;
            if (relay != null) {
                for (var primal : BlockEntityArcaneAssembler.PRIMALS) relayVis += relay.availableCentivis(primal);
            }
            hash = 31 * hash + Long.hashCode(relayVis);
        }
        return 31 * hash + StackSignatures.of(wand.getStackInSlot(PartArcaneCraftingTerminal.WAND_SLOT));
    }
}
