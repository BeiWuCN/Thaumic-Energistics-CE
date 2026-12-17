package com.beiwu.thaumicenergisticsce.blockentity.alchemyprovider;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaStorage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import com.beiwu.thaumicenergisticsce.compat.thaumaturge.TcAura;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergisticsce.block.BlockAlchemyProviderConnection;
import com.beiwu.thaumicenergisticsce.block.ThEBaseBlockEntity;
import com.beiwu.thaumicenergisticsce.registry.TECEBlockEntities;
import com.beiwu.thaumicenergisticsce.registry.capability.CachedEssentiaNeighbours;

/**
 * 炼金供应器连接端：通往供应器的无线源质链路的远端。
 * 它只过路不存储，送达的源质会在下一个 tick 继续前往供应器；
 * 贴在请求的机器旁时，它像线缆式供应器那样从网格应答。
 * 绑定距离不超过 [BlockEntityAlchemyProvider#MAX_LINK_DISTANCE] 格；链路丢了一半会自行清理。
 */
public class BlockEntityAlchemyProviderConnection extends ThEBaseBlockEntity implements IEssentiaStorage {

    /** 每要素在途缓冲的容量上限；不是单次搬运步长，步长由容器自报的可给量决定。 */
    public static final int TRANSFER_LIMIT = 16;

    private static final int TICK_INTERVAL = 10;

    private @Nullable BlockPos providerPos;
    private @Nullable BlockPos deliveryOrigin;

    private final Map<Holder<IAspect>, Integer> buffer = new HashMap<>();
    private final Map<Holder<IAspect>, Integer> pendingDelivery = new HashMap<>();

    private final CachedEssentiaNeighbours neighbours = new CachedEssentiaNeighbours(this);

    private long revision;
    private int tickCounter;

    public BlockEntityAlchemyProviderConnection(BlockPos pos, BlockState state) {
        super(TECEBlockEntities.ALCHEMY_PROVIDER_CONNECTION.get(), pos, state);
    }


    public @Nullable BlockPos linkedProvider() {
        return providerPos;
    }

    public boolean isLinked() {
        return resolveProvider() != null;
    }

    /**
     * 把本接收端绑到供应器上；限制（连多少个、多远）在供应器那边，先问它，被拒时不改动任何一方。
     * @return 链路被拒绝的原因，成功时为 {@code null}
     */
    public @Nullable String link(BlockPos toProvider) {
        if (level == null || level.isClientSide()) {
            return null;
        }
        if (!(level.getBlockEntity(toProvider) instanceof BlockEntityAlchemyProvider provider)) {
            return "not a provider";
        }
        if (!(level.getBlockEntity(worldPosition) instanceof BlockEntityAlchemyProviderConnection)) {
            return "receiver is gone";
        }
        String refusal = provider.addLinkedReceiver(worldPosition);
        if (refusal != null) {
            return refusal;
        }
        if (!toProvider.equals(providerPos)) {
            if (providerPos != null && level.hasChunkAt(providerPos)
                    && level.getBlockEntity(providerPos) instanceof BlockEntityAlchemyProvider previous) {
                previous.removeLinkedReceiver(worldPosition);
            }
            if (!toProvider.equals(deliveryOrigin)) {
                releasePendingDelivery();
            }
        }
        providerPos = toProvider.immutable();
        setChanged();
        updateConnectedState();
        return null;
    }

    public void unlink() {
        releasePendingDelivery();
        if (level != null && !level.isClientSide() && providerPos != null && level.hasChunkAt(providerPos)
                && level.getBlockEntity(providerPos) instanceof BlockEntityAlchemyProvider provider) {
            provider.removeLinkedReceiver(worldPosition);
        }
        providerPos = null;
        setChanged();
        updateConnectedState();
    }

    public @Nullable BlockEntityAlchemyProvider resolveProvider() {
        if (level == null || level.isClientSide() || providerPos == null) {
            return null;
        }
        if (!level.hasChunkAt(providerPos)) {
            return null;
        }
        if (level.getBlockEntity(providerPos) instanceof BlockEntityAlchemyProvider provider) {
            // 自愈：供应器的列表丢了本接收端就补回去（旧存档如此）。
            if (!provider.isLinkedReceiver(worldPosition)) {
                provider.addLinkedReceiver(worldPosition);
            }
            return provider;
        }
        providerPos = null;
        setChanged();
        updateConnectedState();
        return null;
    }

    private @Nullable BlockEntityAlchemyProvider connectedProvider() {
        BlockEntityAlchemyProvider provider = resolveProvider();
        return provider != null && provider.canTransfer() ? provider : null;
    }

    public void updateConnectedState() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(BlockAlchemyProviderConnection.CONNECTED)) {
            return;
        }
        boolean connected = providerPos != null;
        if (state.getValue(BlockAlchemyProviderConnection.CONNECTED) != connected) {
            level.setBlock(worldPosition, state.setValue(BlockAlchemyProviderConnection.CONNECTED, connected), 3);
        }
    }


    public void serverTick() {
        if (level == null || level.isClientSide()) {
            return;
        }
        if (++tickCounter < TICK_INTERVAL) {
            return;
        }
        tickCounter = 0;

        BlockEntityAlchemyProvider provider = connectedProvider();
        if (provider == null) {
            return;
        }
        if (deliveryOrigin != null && !deliveryOrigin.equals(providerPos)) {
            releasePendingDelivery();
        }
        pushBufferToProvider(provider);
        drawFromNeighbours();
        feedSuctionMachines(provider);
    }

    /**
     * 从供应器的网格给接收端旁的机器供料。
     * 抽吸型机器没有容器面，容器路径会让它一直等；先取出再交付。
     */
    private boolean feedSuctionMachines(BlockEntityAlchemyProvider provider) {
        boolean changed = false;
        var requested = new HashSet<Holder<IAspect>>();
        boolean currentOrigin = deliveryOrigin == null || deliveryOrigin.equals(providerPos);
        for (Direction side : Direction.values()) {
            SuctionTarget machine = SuctionTarget.on(neighbours, side);
            if (machine == null) {
                continue;
            }
            Holder<IAspect> wanted = machine.wants();
            if (wanted == null) {
                continue;
            }
            if (!currentOrigin) {
                continue;
            }
            requested.add(wanted);
            int room = machine.roomFor(wanted, BlockEntityAlchemyProvider.MAX_BATCH);
            if (room <= 0) {
                continue;
            }
            int held = pendingDelivery.getOrDefault(wanted, 0);
            int taken = held == 0 ? provider.takeForLink(wanted, room, false) : 0;
            if (taken > 0) {
                deliveryOrigin = providerPos;
            }
            int available = held + taken;
            if (available <= 0) {
                continue;
            }
            int accepted = machine.accept(wanted, Math.min(available, room));
            if (accepted > 0) {
                EssentiaDeliveryFx.spawnSupplyToInput(provider, this, wanted);
            }
            int remaining = available - accepted;
            if (remaining > 0) {
                pendingDelivery.put(wanted, remaining);
            } else {
                pendingDelivery.remove(wanted);
            }
            changed |= taken > 0 || accepted > 0;
        }
        changed |= refundPendingDelivery(requested);
        if (changed) {
            setChanged();
        }
        return changed;
    }

    // Rebinding is not a block removal. Keep any remainder tied to its original network.
    private void releasePendingDelivery() {
        if (level != null && !level.isClientSide() && refundPendingDelivery(Set.of())) setChanged();
    }

    public void releaseOnRemoval() {
        if (level == null || level.isClientSide()) return;
        BlockEntityAlchemyProvider target = providerPos != null && level.hasChunkAt(providerPos)
                && level.getBlockEntity(providerPos) instanceof BlockEntityAlchemyProvider provider ? provider : null;
        if (target != null && target.canTransfer()) refundPendingDelivery(Set.of());
        int points = AlchemyProviderBuffer.drain(buffer, target)
                + AlchemyProviderBuffer.drain(pendingDelivery, null);
        deliveryOrigin = null;
        TcAura.spillEssentia(level, worldPosition, points);
    }

    private boolean refundPendingDelivery(Set<Holder<IAspect>> requested) {
        if (pendingDelivery.isEmpty()) {
            deliveryOrigin = null;
            return false;
        }
        if (level == null || deliveryOrigin == null || !level.hasChunkAt(deliveryOrigin)
                || !(level.getBlockEntity(deliveryOrigin) instanceof BlockEntityAlchemyProvider origin)) {
            return false;
        }
        boolean changed = origin.refundUndelivered(pendingDelivery, requested);
        if (pendingDelivery.isEmpty()) {
            deliveryOrigin = null;
        }
        return changed;
    }

    private boolean pushBufferToProvider(BlockEntityAlchemyProvider provider) {
        if (buffer.isEmpty()) {
            return false;
        }
        boolean moved = false;
        for (var aspect : new ArrayList<>(buffer.keySet())) {
            int held = buffer.getOrDefault(aspect, 0);
            if (held <= 0) {
                buffer.remove(aspect);
                continue;
            }
            int accepted = provider.insertFromLink(aspect, held, false);
            if (accepted > 0) {
                EssentiaDeliveryFx.spawnSupplyToInput(this, provider, aspect);
                moved = true;
            }
            int left = held - accepted;
            if (left <= 0) {
                buffer.remove(aspect);
            } else {
                buffer.put(aspect, left);
            }
        }
        if (moved) {
            revision++;
            setChanged();
        }
        return moved;
    }

    /**
     * 从相邻容器取走源质，只在链路已绑定时做。
     * 没有供应器就无处可去，硬取只会把缓冲撑大。
     */
    private boolean drawFromNeighbours() {
        if (level == null) {
            return false;
        }
        boolean moved = false;
        for (Direction side : Direction.values()) {
            IEssentiaStorage source = neighbours.storage(side);
            if (source == null) {
                continue;
            }
            for (AspectInstance entry : source.contents().entries()) {
                if (entry.amount() <= 0) {
                    continue;
                }
                Holder<IAspect> aspect = entry.aspect();
                int held = buffer.getOrDefault(aspect, 0);
                int space = TRANSFER_LIMIT - held;
                if (space <= 0) {
                    continue;
                }
                // 每个容器每轮只问一次，按它自报的可给量收；返回值再截到剩余空间，
                // 容器自报多于剩余空间时不会把缓冲撑过上限。
                int taken = Math.min(source.extract(aspect, space, false), space);
                if (taken > 0) {
                    buffer.put(aspect, held + taken);
                    revision++;
                    moved = true;
                }
            }
        }
        // 每次访问标一次待保存；每个单位标一次会让区块反复进保存队列。
        if (moved) {
            setChanged();
        }
        return moved;
    }


    @Override
    public int insert(Holder<IAspect> aspect, int amount, boolean simulate) {
        if (aspect == null || amount <= 0 || connectedProvider() == null) {
            return 0;
        }
        int held = buffer.getOrDefault(aspect, 0);
        int space = TRANSFER_LIMIT - held;
        if (space <= 0) {
            return 0;
        }
        int accepted = Math.min(amount, space);
        if (!simulate) {
            buffer.put(aspect, held + accepted);
            revision++;
            setChanged();
        }
        return accepted;
    }

    /**
     * 从供应器的网络取源质给相邻容器，不动缓冲区。
     * 缓冲区装的是正在送入的源质，再发出去会让同一份源质走两条路径。
     */
    @Override
    public int extract(Holder<IAspect> aspect, int amount, boolean simulate) {
        if (aspect == null || amount <= 0) {
            return 0;
        }
        BlockEntityAlchemyProvider provider = resolveProvider();
        if (provider == null) {
            return 0;
        }
        return provider.takeForLink(aspect, Math.min(amount, BlockEntityAlchemyProvider.MAX_BATCH), simulate);
    }

    @Override
    public AspectList contents() {
        if (buffer.isEmpty()) {
            return AspectList.EMPTY;
        }
        var entries = new ArrayList<AspectInstance>();
        buffer.forEach((aspect, amount) -> {
            if (amount > 0) {
                entries.add(new AspectInstance(aspect, amount));
            }
        });
        return AspectList.ofEntries(entries);
    }

    @Override
    public long contentRevision() {
        return revision;
    }


    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (providerPos != null) {
            tag.putLong("ProviderPos", providerPos.asLong());
        }
        // 缓冲要落盘：供应器暂时收不下时源质会停在这里，区块卸载时它已经在手里了。
        ListTag saved = new ListTag();
        buffer.forEach((aspect, amount) -> {
            ResourceKey<IAspect> key = aspect.unwrapKey().orElse(null);
            if (key == null || amount <= 0) {
                return;
            }
            CompoundTag entry = new CompoundTag();
            entry.putString("Aspect", key.location().toString());
            entry.putInt("Amount", amount);
            saved.add(entry);
        });
        tag.put("Buffer", saved);
        if (deliveryOrigin != null) {
            tag.putLong("DeliveryOrigin", deliveryOrigin.asLong());
        }
        if (!pendingDelivery.isEmpty()) {
            var pending = AspectList.ofEntries(pendingDelivery.entrySet().stream()
                    .map(entry -> new AspectInstance(entry.getKey(), entry.getValue())).toList());
            AspectList.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), pending)
                    .result().ifPresent(encoded -> tag.put("PendingDelivery", encoded));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        providerPos = tag.contains("ProviderPos") ? BlockPos.of(tag.getLong("ProviderPos")) : null;
        deliveryOrigin = tag.contains("DeliveryOrigin") ? BlockPos.of(tag.getLong("DeliveryOrigin")) : providerPos;
        pendingDelivery.clear();
        if (tag.contains("PendingDelivery")) {
            AspectList.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag.get("PendingDelivery"))
                    .result().orElse(AspectList.EMPTY).entries()
                    .forEach(entry -> pendingDelivery.put(entry.aspect(), entry.amount()));
        }
        buffer.clear();
        for (Tag element : tag.getList("Buffer", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) element;
            int amount = entry.getInt("Amount");
            ResourceLocation id = ResourceLocation.tryParse(entry.getString("Aspect"));
            if (id == null || amount <= 0) {
                continue;
            }
            Holder<IAspect> aspect;
            try {
                aspect = Aspects.resolve(registries, ResourceKey.create(IAspect.REGISTRY_KEY, id));
            } catch (RuntimeException missing) {
                // 存档里的要素已被数据包删掉：丢这一条，别让整个方块实体加载失败。
                continue;
            }
            if (aspect != null) {
                buffer.put(aspect, amount);
            }
        }
    }

    @Override
    public AbstractContainerMenu createMenu(
            int containerId, Inventory playerInventory,
            Player player) {
        return null;
    }
}
