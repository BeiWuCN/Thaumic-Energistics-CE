package com.beiwu.thaumicenergisticsce.item;

import appeng.hotkeys.HotkeyActions;
import appeng.hotkeys.InventoryHotkeyAction;
import appeng.hotkeys.CuriosHotkeyAction;
import java.util.function.Predicate;
import net.minecraft.world.item.ItemStack;
import com.beiwu.thaumicenergisticsce.registry.TECEItems;

public final class WirelessTerminalShortcuts {
    public static final String ESSENTIA = "thaumicenergisticsce.wireless_essentia_terminal";
    public static final String ARCANE = "thaumicenergisticsce.wireless_arcane_crafting_terminal";

    private WirelessTerminalShortcuts() {}

    public static void register() {
        register(ESSENTIA, stack -> stack.is(TECEItems.WIRELESS_ESSENTIA_TERMINAL.get()),
                (player, locator) -> TECEItems.WIRELESS_ESSENTIA_TERMINAL.get().openFromInventory(player, locator));
        register(ARCANE, stack -> stack.is(TECEItems.WIRELESS_ARCANE_CRAFTING_TERMINAL.get()),
                (player, locator) -> TECEItems.WIRELESS_ARCANE_CRAFTING_TERMINAL.get().openFromInventory(player, locator));
    }

    private static void register(String id, Predicate<ItemStack> item, InventoryHotkeyAction.Opener opener) {
        HotkeyActions.register(new InventoryHotkeyAction(item, opener), id);
        HotkeyActions.register(new CuriosHotkeyAction(item, opener), id);
    }
}
