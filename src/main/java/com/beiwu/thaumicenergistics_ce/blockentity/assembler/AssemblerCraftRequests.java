package com.beiwu.thaumicenergistics_ce.blockentity.assembler;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.datafix.DataFixTypes;

/** Tracks CPU jobs accepted by assemblers, including cancellation while an assembler is unloaded. */
public final class AssemblerCraftRequests extends SavedData {
    private static final ThreadLocal<UUID> DISPATCH = new ThreadLocal<>();
    // The magnitude counts outstanding crafts. A negative count marks a canceled CPU job.
    private final Map<UUID, Integer> requests = new HashMap<>();

    private static final Factory<AssemblerCraftRequests> FACTORY =
            new Factory<>(AssemblerCraftRequests::new, AssemblerCraftRequests::load, DataFixTypes.LEVEL);

    private static AssemblerCraftRequests get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, "tece_assembler_crafts");
    }

    private static AssemblerCraftRequests load(CompoundTag tag, HolderLookup.Provider registries) {
        var data = new AssemblerCraftRequests();
        for (String key : tag.getAllKeys()) {
            data.requests.put(UUID.fromString(key), tag.getInt(key));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        requests.forEach((id, count) -> tag.putInt(id.toString(), count));
        return tag;
    }

    public static boolean dispatch(UUID id, BooleanSupplier push) {
        UUID previous = DISPATCH.get();
        DISPATCH.set(id);
        try {
            return push.getAsBoolean();
        } finally {
            if (previous == null) {
                DISPATCH.remove();
            } else {
                DISPATCH.set(previous);
            }
        }
    }

    public static UUID accepted(ServerLevel level) {
        UUID id = DISPATCH.get();
        if (id != null) {
            var data = get(level);
            data.requests.merge(id, 1, (count, one) -> count < 0 ? count - one : count + one);
            data.setDirty();
        }
        return id;
    }

    public static void cancel(ServerLevel level, UUID id) {
        var data = get(level);
        Integer count = data.requests.get(id);
        if (count != null && count > 0) {
            data.requests.put(id, -count);
            data.setDirty();
        }
    }

    public static boolean isCanceled(ServerLevel level, UUID id) {
        return get(level).requests.getOrDefault(id, 0) < 0;
    }

    public static void released(ServerLevel level, UUID id) {
        var data = get(level);
        Integer count = data.requests.get(id);
        if (count != null) {
            if (Math.abs(count) == 1) {
                data.requests.remove(id);
            } else {
                data.requests.put(id, count - Integer.signum(count));
            }
            data.setDirty();
        }
    }
}
