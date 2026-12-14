package com.beiwu.thaumicenergistics_ce.compat.thaumaturge;

import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.IAspectSource;
import com.leclowndu93150.thaumaturge.content.essentia.reservoir.BlockEntityEssentiaReservoir;
import net.minecraft.core.Holder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Exposes the reservoir's existing outlet to the infusion matrix. */
public record ReservoirInfusionSource(BlockEntityEssentiaReservoir reservoir) implements IAspectSource {
    @Override
    public AspectList getAspects() {
        return reservoir.contents();
    }

    @Override
    public boolean drain(Holder<IAspect> aspect, int amount) {
        var outlet = reservoir.getBlockState().getValue(BlockStateProperties.FACING);
        return reservoir.extract(aspect, amount, outlet, false) == amount;
    }

    @Override
    public boolean isBlocked() {
        return reservoir.isRemoved();
    }

    @Override
    public boolean accepts(Holder<IAspect> aspect) {
        return false;
    }

    @Override
    public int fill(Holder<IAspect> aspect, int amount) {
        return amount;
    }

    @Override
    public void setAspects(AspectList aspects) {
        // Infusion can only withdraw through the outlet.
    }
}
