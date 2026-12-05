package com.beiwu.thaumicenergistics_ce.integration.ae2;

import appeng.api.networking.security.IActionHost;
import appeng.api.networking.security.IActionSource;
import java.util.Optional;
import net.minecraft.world.entity.player.Player;

/** Storage action that must bypass alchemy dispatch buffers. */
public record EssentiaRefundSource(IActionSource delegate) implements IActionSource {
    @Override
    public Optional<Player> player() {
        return delegate.player();
    }

    @Override
    public Optional<IActionHost> machine() {
        return delegate.machine();
    }

    @Override
    public <T> Optional<T> context(Class<T> contextClass) {
        return delegate.context(contextClass);
    }
}
