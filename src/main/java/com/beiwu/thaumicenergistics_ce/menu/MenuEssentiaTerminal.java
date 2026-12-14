package com.beiwu.thaumicenergistics_ce.menu;

import appeng.api.storage.ITerminalHost;
import com.beiwu.thaumicenergistics_ce.integration.ae2.essentia.EssentiaFillHelper;
import net.minecraft.network.protocol.game.ClientboundSetCursorItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;

public class MenuEssentiaTerminal extends MenuEssentiaTerminalBase {

    public MenuEssentiaTerminal(MenuType<?> menuType, int id, Inventory playerInventory, ITerminalHost host) {
        super(menuType, id, playerInventory, host);
    }

    @Override
    public void removed(Player player) {
        boolean hadContainer = player instanceof ServerPlayer && EssentiaFillHelper.isSupportedContainer(getCarried());
        super.removed(player);
        // Cursor updates are not scoped to a menu id. A late fill can reach
        // the inventory screen after vanilla has already returned the stack.
        if (hadContainer && player instanceof ServerPlayer serverPlayer && !serverPlayer.hasDisconnected()
                && player.containerMenu == this && getCarried().isEmpty()) {
            serverPlayer.connection.send(new ClientboundSetCursorItemPacket(player.inventoryMenu.getCarried()));
        }
    }
}
