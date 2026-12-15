package com.beiwu.thaumicenergisticsce.registry;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import com.beiwu.thaumicenergisticsce.blockentity.BlockEntityDistillationEncoder;
import com.beiwu.thaumicenergisticsce.blockentity.BlockEntityEssentiaCellWorkbench;
import com.beiwu.thaumicenergisticsce.blockentity.assembler.BlockEntityArcaneAssembler;
import com.beiwu.thaumicenergisticsce.blockentity.inscriber.BlockEntityKnowledgeInscriber;
import com.beiwu.thaumicenergisticsce.blockentity.vibrationchamber.BlockEntityEssentiaVibrationChamber;
import com.beiwu.thaumicenergisticsce.menu.MenuArcaneAssembler;
import com.beiwu.thaumicenergisticsce.menu.MenuDistillationEncoder;
import com.beiwu.thaumicenergisticsce.menu.MenuEssentiaCellWorkbench;
import com.beiwu.thaumicenergisticsce.menu.MenuEssentiaVibrationChamber;
import com.beiwu.thaumicenergisticsce.menu.MenuKnowledgeInscriber;

public final class MachineMenus {

    private MachineMenus() {}

    public static AbstractContainerMenu arcaneAssembler(
            int containerId, Inventory inventory, BlockEntityArcaneAssembler assembler) {
        return new MenuArcaneAssembler(containerId, inventory, assembler);
    }

    public static AbstractContainerMenu knowledgeInscriber(
            int containerId, Inventory inventory, BlockEntityKnowledgeInscriber inscriber) {
        return new MenuKnowledgeInscriber(containerId, inventory, inscriber);
    }

    public static AbstractContainerMenu essentiaVibrationChamber(
            int containerId, Inventory inventory, BlockEntityEssentiaVibrationChamber chamber) {
        return new MenuEssentiaVibrationChamber(containerId, inventory, chamber);
    }

    public static AbstractContainerMenu essentiaCellWorkbench(
            int containerId, Inventory inventory, BlockEntityEssentiaCellWorkbench workbench) {
        return new MenuEssentiaCellWorkbench(containerId, inventory, workbench);
    }

    public static AbstractContainerMenu distillationEncoder(
            int containerId, Inventory inventory, BlockEntityDistillationEncoder encoder) {
        return new MenuDistillationEncoder(containerId, inventory, encoder);
    }
}
