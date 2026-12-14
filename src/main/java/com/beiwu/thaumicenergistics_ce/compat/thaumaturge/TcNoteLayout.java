package com.beiwu.thaumicenergistics_ce.compat.thaumaturge;

import com.leclowndu93150.thaumaturge.content.research.note.HexGrid;
import com.leclowndu93150.thaumaturge.content.research.note.ResearchNoteData;
import java.util.ArrayList;
import java.util.Optional;
import net.minecraft.util.RandomSource;

public final class TcNoteLayout {
    private TcNoteLayout() {}

    // Keep the original roots and their outer ring. Alternating candidate cells
    // on the next ring leave an open route around each gap, even on small notes.
    public static ResearchNoteData spaceHoles(ResearchNoteData note, int complexity, RandomSource random) {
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
        return note.withCells(layout);
    }
}
