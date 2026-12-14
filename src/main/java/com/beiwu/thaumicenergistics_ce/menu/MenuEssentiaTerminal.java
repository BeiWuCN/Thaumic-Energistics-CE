package com.beiwu.thaumicenergistics_ce.menu;

import appeng.api.storage.ITerminalHost;
import appeng.menu.me.common.MEStorageMenu;
import com.beiwu.thaumicenergistics_ce.integration.ae2.essentia.EssentiaFillHelper;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;

/**
 * 源质终端的菜单，由线缆部件和无线物品共用。
 * 常规的一切都来自 AE2 的 {@link MEStorageMenu}，源质只加上自己的键类型。
 * 源质搬运继承自 {@link MenuEssentiaTerminalBase}，只管玩家手持的容器；
 * 提供哪些键类型由宿主的 [KeyTypeSelection] 决定。
 */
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
            serverPlayer.connection.send(new ClientboundContainerSetSlotPacket(
                    ClientboundContainerSetSlotPacket.CARRIED_ITEM, 0, -1, player.inventoryMenu.getCarried()));
        }
    }
}
