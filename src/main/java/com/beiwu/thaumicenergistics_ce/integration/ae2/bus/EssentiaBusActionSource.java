package com.beiwu.thaumicenergistics_ce.integration.ae2.bus;

import appeng.api.networking.security.IActionHost;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.storage.MEStorage;
import com.beiwu.thaumicenergistics_ce.util.ThELog;
import java.util.Optional;
import net.minecraft.world.entity.player.Player;

public final class EssentiaBusActionSource implements IActionSource {
    private final IActionSource delegate;
    private boolean reported;

    public EssentiaBusActionSource(IActionSource delegate) {
        this.delegate = delegate;
    }

    public IActionSource delegate() {
        return delegate;
    }

    public void logFailure(MEStorage mount, AEKey key, RuntimeException failure) {
        if (!reported) {
            reported = true;
            ThELog.LOG.debug("[essentia-bus] storage mount {} failed while transferring {}",
                    mount.getClass().getName(), key, failure);
        }
    }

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

