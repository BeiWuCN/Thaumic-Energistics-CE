package com.beiwu.thaumicenergistics_ce.mixin;

import com.beiwu.thaumicenergistics_ce.ThEIds;
import com.beiwu.thaumicenergistics_ce.client.gui.TECEGuide;
import net.minecraft.resources.Identifier;
import com.leclowndu93150.thaumaturge.client.screen.research.detail.EntryDetailModel;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.leclowndu93150.thaumaturge.client.screen.research.EntryDetailScreen", remap = false)
abstract class ResearchGuideLinkMixin extends Screen {
    @Shadow @Final private EntryDetailModel model;

    protected ResearchGuideLinkMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void tece$addGuideLink(CallbackInfo callback) {
        Identifier id = model.entryId();
        if (!id.getNamespace().equals(ThEIds.MODID)) {
            return;
        }
        String page = TECEGuide.researchPage(id.getPath());
        if (page != null) {
            addRenderableWidget(Button.builder(Component.translatable("thaumicenergistics_ce.guide.open"),
                    button -> {
                        if (minecraft.player != null) {
                            TECEGuide.open(minecraft.player, page);
                        }
                    }).bounds(width - 94, height - 26, 88, 20).build());
        }
    }
}
