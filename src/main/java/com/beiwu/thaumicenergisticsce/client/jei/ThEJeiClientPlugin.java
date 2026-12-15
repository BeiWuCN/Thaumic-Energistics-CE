package com.beiwu.thaumicenergisticsce.client.jei;

import appeng.client.gui.implementations.IOBusScreen;
import appeng.client.gui.implementations.InterfaceScreen;
import appeng.client.gui.implementations.StorageBusScreen;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import net.minecraft.resources.Identifier;
import com.beiwu.thaumicenergisticsce.ThEIds;
import com.beiwu.thaumicenergisticsce.client.gui.ScreenDistillationEncoder;
import com.beiwu.thaumicenergisticsce.client.gui.ScreenEssentiaCellWorkbench;
import com.beiwu.thaumicenergisticsce.client.gui.ScreenKnowledgeInscriber;

@JeiPlugin
public class ThEJeiClientPlugin implements IModPlugin {
    @Override
    public void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime runtime) {
        runtime.getIngredientManager().removeIngredientsAtRuntime(
                mezz.jei.api.constants.VanillaTypes.ITEM_STACK,
                java.util.List.of(com.beiwu.thaumicenergisticsce.registry.TECEItems.GACHA_BOX_AGGREGATOR.get().getDefaultInstance()));
    }


    private static final Identifier UID =
            Identifier.fromNamespaceAndPath(ThEIds.MODID, "jei_client_plugin");

    @Override
    public Identifier getPluginUid() {
        return UID;
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGhostIngredientHandler(
                ScreenKnowledgeInscriber.class, new KnowledgeInscriberGhostIngredientHandler());
        registration.addGhostIngredientHandler(
                ScreenEssentiaCellWorkbench.class, new CellWorkbenchGhostIngredientHandler());
        registration.addGhostIngredientHandler(
                ScreenDistillationEncoder.class, new DistillationEncoderGhostIngredientHandler());
        registration.addGhostIngredientHandler(InterfaceScreen.class, new EssentiaBusGhostIngredientHandler<>());
        registration.addGhostIngredientHandler(
                IOBusScreen.class, new EssentiaBusGhostIngredientHandler<IOBusScreen>());
        registration.addGhostIngredientHandler(com.beiwu.thaumicenergisticsce.client.gui.ScreenEssentiaLevelEmitter.class,
                new EssentiaLevelEmitterGhostIngredientHandler());
        registration.addGhostIngredientHandler(
                StorageBusScreen.class, new EssentiaBusGhostIngredientHandler<StorageBusScreen>());
    }
}
