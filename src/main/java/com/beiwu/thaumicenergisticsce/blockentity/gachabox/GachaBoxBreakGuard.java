package com.beiwu.thaumicenergisticsce.blockentity.gachabox;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import com.beiwu.thaumicenergisticsce.ThEIds;
import com.beiwu.thaumicenergisticsce.block.BlockGachaBox;

@EventBusSubscriber(modid = ThEIds.MODID)
public final class GachaBoxBreakGuard {

    private GachaBoxBreakGuard() {}

    @SubscribeEvent
    public static void onBreak(BreakBlockEvent event) {
        boolean upper = event.getState().getBlock() instanceof com.beiwu.thaumicenergisticsce.block.BlockGachaBoxSpace;
        if (!(event.getState().getBlock() instanceof BlockGachaBox) && !upper) {
            return;
        }
        Player player = event.getPlayer();
        if (player.isCreative()) {
            return;
        }
        if (event.getLevel().getBlockEntity(upper ? event.getPos().below() : event.getPos()) instanceof BlockEntityGachaBox box
                && box.hasJar()
                && !box.mayTakeBrain(player)) {
            event.setCanceled(true);
            player.sendOverlayMessage(
                    Component.translatable(
                            "block.thaumicenergisticsce.gacha_box.bound_to_other",
                            box.ownerName() == null ? "" : box.ownerName()));
        }
    }
}
