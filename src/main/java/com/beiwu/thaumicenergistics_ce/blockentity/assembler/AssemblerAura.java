package com.beiwu.thaumicenergistics_ce.blockentity.assembler;

import com.beiwu.thaumicenergistics_ce.compat.thaumaturge.TcAura;

final class AssemblerAura {
    private AssemblerAura() {}

    static float around(BlockEntityArcaneAssembler owner) {
        return owner.getLevel() == null ? -1.0F : TcAura.vis(owner.getLevel(), owner.getBlockPos(), owner.upgrades().hasVisConnection());
    }

    static int capacity(BlockEntityArcaneAssembler owner) {
        return owner.getLevel() == null ? 0 : TcAura.auraBase(owner.getLevel(), owner.getBlockPos(), owner.upgrades().hasVisConnection());
    }

    static float drain(BlockEntityArcaneAssembler owner, float amount) {
        if (owner.getLevel() == null || amount <= 0) return 0;
        try (var transaction = com.leclowndu93150.thaumaturge.api.transaction.Transaction.openRoot()) {
            float drained = TcAura.drainVis(owner.getLevel(), owner.getBlockPos(), amount,
                    owner.upgrades().hasVisConnection(), transaction);
            transaction.commit();
            return drained;
        }
    }
}
