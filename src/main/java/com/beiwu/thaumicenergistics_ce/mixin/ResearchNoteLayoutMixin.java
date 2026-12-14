package com.beiwu.thaumicenergistics_ce.mixin;

import com.beiwu.thaumicenergistics_ce.ThEIds;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.content.research.note.HexGrid;
import com.leclowndu93150.thaumaturge.content.research.note.NoteGenerator;
import com.leclowndu93150.thaumaturge.content.research.note.ResearchNoteData;
import java.util.ArrayList;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = NoteGenerator.class, remap = false)
abstract class ResearchNoteLayoutMixin {
    // Keep the original roots and their outer ring. Alternating candidate cells
    // on the next ring leave an open route around each gap, even on small notes.
    @Inject(method = "generate", at = @At("RETURN"), cancellable = true)
    private static void tece$spaceHoles(ResourceLocation entry, int index, AspectList anchors, int complexity,
            RandomSource random, CallbackInfoReturnable<ResearchNoteData> result) {
        if (!ThEIds.MODID.equals(entry.getNamespace()) || complexity < 1 || complexity > 3) return;

        var note = result.getReturnValue();
        var cells = note.cellMap();
        var ring = HexGrid.ring(complexity);
        var candidates = new ArrayList<HexGrid.Hex>();
        for (int i = random.nextInt(2); i < ring.size(); i += 2) {
            candidates.add(ring.get(i));
        }
        int holes = 2 * complexity;
        while (candidates.size() > holes) candidates.remove(random.nextInt(candidates.size()));

        var layout = new ArrayList<ResearchNoteData.Cell>();
        for (var hex : HexGrid.disk(complexity + 1)) {
            if (candidates.contains(hex)) continue;
            var cell = cells.get(hex);
            layout.add(cell != null ? cell : new ResearchNoteData.Cell(hex, ResearchNoteData.TYPE_BLANK, Optional.empty()));
        }
        result.setReturnValue(note.withCells(layout));
    }
}
