package com.beiwu.thaumicenergistics_ce.mixin;

import com.beiwu.thaumicenergistics_ce.client.render.GolemGear;
import com.leclowndu93150.thaumaturge.client.golem.GolemRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = GolemRenderState.class, remap = false)
public abstract class GolemGearMixin implements GolemGear {
    @Unique private boolean tece$goggles;
    @Unique private boolean tece$wand;
    @Unique private boolean tece$transfer;

    @Unique private float tece$ponder = -1;

    public float tece$ponder() { return tece$ponder; }

    public void tece$set(boolean goggles, boolean wand, boolean transfer, float ponder) {
        tece$ponder = ponder;
        tece$transfer = transfer;
        tece$goggles = goggles;
        tece$wand = wand;
    }

    public boolean tece$goggles() { return tece$goggles; }
    public boolean tece$transfer() { return tece$transfer; }
    public boolean tece$wand() { return tece$wand; }
}
