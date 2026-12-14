package com.beiwu.thaumicenergistics_ce.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import com.beiwu.thaumicenergistics_ce.ThEIds;

public record GolemBackpackPayload(int entityId, int status, int skinOrdinal, ItemStack cargo) implements CustomPacketPayload {

    public GolemBackpackPayload(int entityId, int status, int skinOrdinal) {
        this(entityId, status, skinOrdinal, ItemStack.EMPTY);
    }

    public static final int STATUS_PONDER = 5;
    public static final int STATUS_TRANSFER = 4;
    public static final int STATUS_NO_BACKPACK = 0;
    public static final int STATUS_IN_RANGE = 1;
    public static final int STATUS_OUT_OF_RANGE = 2;
    public static final int STATUS_WORKING = 3;

    public static final CustomPacketPayload.Type<GolemBackpackPayload> TYPE =
            new CustomPacketPayload.Type<>(ThEIds.id("golem_backpack"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GolemBackpackPayload> CODEC = StreamCodec.of(
            (buffer, payload) -> {
                buffer.writeVarInt(payload.entityId);
                buffer.writeVarInt(payload.status);
                buffer.writeVarInt(payload.skinOrdinal);
                if (payload.status == STATUS_TRANSFER) ItemStack.STREAM_CODEC.encode(buffer, payload.cargo);
            },
            buffer -> {
                int entity = buffer.readVarInt(), status = buffer.readVarInt(), skin = buffer.readVarInt();
                return new GolemBackpackPayload(entity, status, skin,
                        status == STATUS_TRANSFER ? ItemStack.STREAM_CODEC.decode(buffer) : ItemStack.EMPTY);
            });

    @Override
    public CustomPacketPayload.Type<GolemBackpackPayload> type() {
        return TYPE;
    }
}
