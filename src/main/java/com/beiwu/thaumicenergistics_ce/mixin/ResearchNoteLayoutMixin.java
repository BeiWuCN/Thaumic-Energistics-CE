package com.beiwu.thaumicenergistics_ce.mixin;

import com.beiwu.thaumicenergistics_ce.compat.thaumaturge.TcNoteLayout;
import com.beiwu.thaumicenergistics_ce.ThEIds;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.content.research.note.ResearchNoteData;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.leclowndu93150.thaumaturge.content.research.note.NoteGenerator", remap = false)
abstract class ResearchNoteLayoutMixin {
    @Inject(method = "generate", at = @At("RETURN"), cancellable = true)
    private static void tece$spaceHoles(Identifier entry, int index, AspectList anchors, int complexity,
            RandomSource random, CallbackInfoReturnable<ResearchNoteData> result) {
        if (!ThEIds.MODID.equals(entry.getNamespace()) || complexity < 1 || complexity > 3) return;
        result.setReturnValue(TcNoteLayout.spaceHoles(result.getReturnValue(), complexity, random));
    }
}
