package com.beiwu.thaumicenergistics_ce.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import com.beiwu.thaumicenergistics_ce.ThEIds;
import com.beiwu.thaumicenergistics_ce.item.ItemWirelessArcaneCraftingTerminal;
import com.beiwu.thaumicenergistics_ce.registry.TECEItems;

public record ArcaneUnbindPayload() implements CustomPacketPayload {

    public static final ArcaneUnbindPayload INSTANCE = new ArcaneUnbindPayload();

    public static final Type<ArcaneUnbindPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(ThEIds.MODID, "arcane_terminal_unbind"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ArcaneUnbindPayload> CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<ArcaneUnbindPayload> type() {
        return TYPE;
    }

    public static boolean supports(ItemStack stack) {
        return stack.is(TECEItems.WIRELESS_ARCANE_CRAFTING_TERMINAL.get())
                || stack.is(TECEItems.WIRELESS_ESSENTIA_TERMINAL.get());
    }

    public void handle(Player player) {
        ItemStack held = player.getMainHandItem();
        if (player.isSecondaryUseActive() && supports(held) && ItemWirelessArcaneCraftingTerminal.unbind(held)) {
            Component message = Component.translatable("item.thaumicenergistics_ce.wireless_terminal.cleared");
            player.sendOverlayMessage(message);
        }
    }
}
