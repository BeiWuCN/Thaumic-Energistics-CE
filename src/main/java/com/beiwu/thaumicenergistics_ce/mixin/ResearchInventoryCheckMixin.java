package com.beiwu.thaumicenergistics_ce.mixin;

import com.beiwu.thaumicenergistics_ce.ThEIds;
import com.leclowndu93150.thaumaturge.api.research.IResearchEntry;
import com.leclowndu93150.thaumaturge.api.research.IResearchStage;
import com.leclowndu93150.thaumaturge.api.research.ResearchRequirement;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.leclowndu93150.thaumaturge.content.research.ResearchManager", remap = false)
abstract class ResearchInventoryCheckMixin {
    @WrapOperation(method = "consume", at = @At(value = "INVOKE",
            target = "Lcom/leclowndu93150/thaumaturge/content/research/ResearchManager;removeMatching(Lnet/minecraft/world/entity/player/Inventory;Lcom/leclowndu93150/thaumaturge/api/research/ResearchRequirement;)V"))
    private static void tece$checkItemsWithoutTaking(Inventory inventory, ResearchRequirement requirement,
            Operation<Void> original, ServerPlayer player, IResearchEntry entry, IResearchStage stage) {
        if (entry.category().unwrapKey().filter(key -> key.identifier().getNamespace().equals(ThEIds.MODID)).isEmpty()) {
            original.call(inventory, requirement);
        }
    }
}
