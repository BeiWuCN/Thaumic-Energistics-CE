package com.beiwu.thaumicenergistics_ce.blockentity.assembler;

/** One point of aura can cover one missing primal or one point of the plain bill. */
final class AssemblerVisPayment {
    record Plan(int auraVis, int[] remainingElements) {}

    private AssemblerVisPayment() {}

    static int missing(int[] stored, int[] required) {
        int deficit = 0;
        for (int i = 0; i < stored.length; i++) {
            deficit += Math.max(0, required[i] - stored[i]);
        }
        return deficit;
    }

    static Plan plan(int[] stored, int availableAura, int baseVis, int[] required) {
        if (stored.length != 6 || required.length != 6 || baseVis < 0 || availableAura < 0) return null;
        int[] remaining = new int[6];
        int spare = 0;
        for (int i = 0; i < 6; i++) {
            if (stored[i] < 0 || required[i] < 0) return null;
            remaining[i] = Math.max(0, stored[i] - required[i]);
            spare += remaining[i];
        }
        // Reserve the matching primals first. An unrelated primal cannot supply a missing type.
        int deficit = missing(stored, required);
        if (deficit > availableAura) return null;
        int direct = Math.min(baseVis, availableAura - deficit);
        int fromBuffer = baseVis - direct;
        if (fromBuffer > spare) return null;
        // Spend the untyped remainder proportionally, carrying rounding into later slots.
        for (int i = 0; i < 6 && fromBuffer > 0; i++) {
            int take = (int) ((long) remaining[i] * fromBuffer / spare);
            spare -= remaining[i];
            remaining[i] -= take;
            fromBuffer -= take;
        }
        return new Plan(direct + deficit, remaining);
    }
}
