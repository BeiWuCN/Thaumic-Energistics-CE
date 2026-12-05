package com.beiwu.thaumicenergistics_ce.integration.jade;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IServerDataProvider;
import com.beiwu.thaumicenergistics_ce.ThEIds;
import com.beiwu.thaumicenergistics_ce.blockentity.alchemyprovider.BlockEntityAlchemyProvider;

public class AlchemyProviderProvider implements IServerDataProvider<BlockAccessor> {

    public static final AlchemyProviderProvider INSTANCE = new AlchemyProviderProvider();

    /** 与 {@code client.jade.AlchemyProviderTooltip} 共用：Jade 按 UID 配对两半。 */
    public static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath(ThEIds.MODID, "alchemy_provider");

    /** {@link #appendServerData} 的传输格式，tooltip 那一半读回它。 */
    public static final String TAG_RECEIVERS = "Receivers";


    @Override
    public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
        if (!(accessor.getBlockEntity() instanceof BlockEntityAlchemyProvider provider)) {
            return;
        }
        tag.putInt(TAG_RECEIVERS, provider.linkedReceiverCount());
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }
}
