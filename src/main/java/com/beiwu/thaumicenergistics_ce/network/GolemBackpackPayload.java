package com.beiwu.thaumicenergistics_ce.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import com.beiwu.thaumicenergistics_ce.ThEIds;

/**
 * 傀儡背包长什么样，告知正在看它的玩家。
 * 背包存在傀儡的持久数据里，原版从不同步，按定时器发送而非随变化发送。
 * @param entityId 该傀儡
 * @param status {@link #STATUS_NO_BACKPACK}、{@link #STATUS_IN_RANGE} 或 {@link #STATUS_OUT_OF_RANGE}
 * @param skinOrdinal 该皮肤在 {@code BackpackSkins} 中的序号
 */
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

    /** 把载荷交给客户端安装的接收者。协议包不指名客户端类。
     * 注册器本来就在主线程上跑处理器，这里不再入队第二次。 */
    public void handleOnClient(Player player) {
        ClientSinks.acceptGolemBackpack(this);
    }
}
