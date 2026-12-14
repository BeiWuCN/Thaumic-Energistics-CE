package com.beiwu.thaumicenergistics_ce.integration.ae2;

import com.beiwu.thaumicenergistics_ce.compat.thaumaturge.TcRegistry;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;
import com.leclowndu93150.thaumaturge.api.aspect.AspectComponents;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

public final class AEssentiaKey extends AEKey {

    private static final Map<Identifier, AEssentiaKey> CACHE = new ConcurrentHashMap<>();

    public static final MapCodec<AEssentiaKey> MAP_CODEC = RecordCodecBuilder.mapCodec(builder -> builder.group(
            Identifier.CODEC.fieldOf("id").forGetter(AEssentiaKey::getId)
    ).apply(builder, AEssentiaKey::of));

    public static final StreamCodec<RegistryFriendlyByteBuf, AEssentiaKey> STREAM_CODEC =
            StreamCodec.composite(
                    Identifier.STREAM_CODEC,
                    AEssentiaKey::getId,
                    AEssentiaKey::of);

    private final Identifier id;

    private AEssentiaKey(Identifier id) {
        this.id = id;
    }

    public static AEssentiaKey of(Identifier id) {
        return CACHE.computeIfAbsent(id, AEssentiaKey::new);
    }

    public static @Nullable AEssentiaKey of(Holder<IAspect> aspect) {
        return aspect.unwrapKey().map(key -> of(key.identifier())).orElse(null);
    }

    public static AEssentiaKey fromPacket(RegistryFriendlyByteBuf buffer) {
        return of(Identifier.STREAM_CODEC.decode(buffer));
    }

    @Override
    public AEKeyType getType() {
        return AEssentiaKeyType.INSTANCE;
    }

    @Override
    public Identifier getId() {
        return id;
    }

    @Override
    public Object getPrimaryKey() {
        return id;
    }

    @Override
    public AEKey dropSecondary() {
        return this;
    }

    @Override
    public boolean hasComponents() {
        return false;
    }

    @Override
    public void toTag(ValueOutput output) {
        output.store(MAP_CODEC, this);
    }

    @Override
    public void writeToPacket(RegistryFriendlyByteBuf buffer) {
        Identifier.STREAM_CODEC.encode(buffer, id);
    }

    @Override
    protected Component computeDisplayName() {
        Holder<IAspect> aspect = resolveAspect();
        return aspect == null
                ? Component.literal(id.getPath())
                : AspectComponents.trueName(aspect);
    }

    public @Nullable Holder<IAspect> resolveAspect() {
        var registries = AEssentiaKeyType.clientOrServerRegistries();
        return registries == null ? null : AEssentiaKeyType.aspectOf(registries, id);
    }

    @Override
    public void addDrops(long amount, List<ItemStack> drops, Level level, BlockPos pos) {
        if (level == null || amount <= 0) {
            return;
        }
        var aspect = AEssentiaKeyType.aspectOf(level.registryAccess(), id);
        if (aspect == null) {
            return;
        }
        int capacity = TcRegistry.phialCapacity();
        if (amount >= capacity) {
            ItemStack full = TcRegistry.filledPhial(aspect, capacity);
            while (amount >= capacity) {
                int count = (int) Math.min(full.getMaxStackSize(), amount / capacity);
                drops.add(full.copyWithCount(count));
                amount -= (long) count * capacity;
            }
        }
        if (amount > 0) {
            drops.add(TcRegistry.filledPhial(aspect, (int) amount));
        }
    }

    @Override
    public boolean equals(Object other) {
        return this == other || (other instanceof AEssentiaKey key && id.equals(key.id));
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "AEssentiaKey{" + id + "}";
    }
}
