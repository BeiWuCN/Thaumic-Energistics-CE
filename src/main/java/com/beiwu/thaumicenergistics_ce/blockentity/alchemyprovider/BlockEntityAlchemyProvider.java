package com.beiwu.thaumicenergistics_ce.blockentity.alchemyprovider;

import com.mojang.serialization.Codec;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import appeng.api.config.AccessRestriction;
import appeng.api.config.Actionable;
import appeng.api.networking.energy.IAEPowerStorage;
import com.beiwu.thaumicenergistics_ce.integration.ae2.EssentiaRefundSource;
import appeng.api.config.PowerMultiplier;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IGridNodeListener;
import appeng.api.networking.energy.IEnergyService;
import appeng.api.networking.security.IActionSource;
import appeng.api.networking.storage.IStorageService;
import appeng.api.networking.ticking.IGridTickable;
import appeng.api.networking.ticking.TickRateModulation;
import appeng.api.networking.ticking.TickingRequest;
import appeng.api.storage.IStorageMounts;
import appeng.api.storage.IStorageProvider;
import appeng.api.storage.MEStorage;
import appeng.blockentity.grid.AENetworkedBlockEntity;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaStorage;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.core.Holder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import com.beiwu.thaumicenergistics_ce.integration.ae2.bus.EssentiaBusActionSource;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergistics_ce.block.BlockAlchemyProvider;
import com.beiwu.thaumicenergistics_ce.registry.TECEBlockEntities;
import com.beiwu.thaumicenergistics_ce.integration.ae2.AEssentiaKey;

public class BlockEntityAlchemyProvider extends AENetworkedBlockEntity
        implements IStorageProvider, IGridTickable, IEssentiaStorage, IAEPowerStorage {

    public static final int BUFFER_PER_ASPECT = 16;

    public static final int MAX_LINKED_RECEIVERS = 8;

    public static final int MAX_LINK_DISTANCE = 32;

    public static final double AE_PER_ESSENTIA = 10.0;

    public static final double AE_CACHE = 1_600.0;

    private static final int TICK_RATE_ACTIVE = 10;
    private static final int TICK_RATE_IDLE = 40;

    private final AlchemyProviderBuffer buffer = new AlchemyProviderBuffer(this);

    private double cacheAE;
    private double pendingEnergyRefund;

    private final ReceiverLinks links = new ReceiverLinks(this);

    private final IActionSource actionSource =
            IActionSource.ofMachine(this);
    private final IActionSource refundSource = new EssentiaRefundSource(actionSource);

    public BlockEntityAlchemyProvider(BlockPos pos, BlockState state) {
        super(TECEBlockEntities.ALCHEMY_PROVIDER.get(), pos, state);
        links.updateIdlePower();
        getMainNode()
                .addService(IStorageProvider.class, this)
                .addService(IGridTickable.class, this);
    }

    @Override
    public void onMainNodeStateChanged(IGridNodeListener.State state) {
        updateLit();
    }

    @Override
    public void onReady() {
        super.onReady();
        updateLit();
    }

    private void updateLit() {
        if (level == null || level.isClientSide()) {
            return;
        }
        boolean active = getMainNode().isActive();
        BlockState current = getBlockState();
        if (current.hasProperty(BlockAlchemyProvider.LIT)
                && current.getValue(BlockAlchemyProvider.LIT) != active) {
            level.setBlock(worldPosition, current.setValue(BlockAlchemyProvider.LIT, active), Block.UPDATE_ALL);
        }
    }

    @Override
    public void mountInventories(IStorageMounts mounts) {
        mounts.mount(new AlchemyProviderStorage(this));
    }

    @Override
    public TickingRequest getTickingRequest(IGridNode node) {
        return new TickingRequest(TICK_RATE_ACTIVE, TICK_RATE_IDLE, false);
    }

    @Override
    public TickRateModulation tickingRequest(IGridNode node, int ticksSinceLast) {
        if (level == null || level.isClientSide()) {
            return TickRateModulation.IDLE;
        }
        retryEnergyRefund();
        fillCache();
        if (!getMainNode().isActive() || !buffer.hasWork()) {
            if (pruneDeadReceivers()) {
                return TickRateModulation.URGENT;
            }
            return TickRateModulation.SLOWER;
        }

        boolean moved = buffer.push();
        return moved ? TickRateModulation.URGENT : TickRateModulation.SLOWER;
    }


    @Override
    public int insert(Holder<IAspect> aspect, int amount, TransactionContext transaction) {
        return canTransfer() ? buffer.insert(aspect, amount, transaction) : 0;
    }

    public int previewInsert(Holder<IAspect> aspect, int amount) {
        return aspect == null || !canTransfer() ? 0 : buffer.previewInsert(aspect, amount);
    }

    public int insertFromLink(Holder<IAspect> aspect, int amount, TransactionContext transaction) {
        if (aspect == null || amount <= 0) {
            return 0;
        }
        int accepted = buffer.previewInsert(aspect, amount);
        if (accepted <= 0) {
            return 0;
        }
        int[] inserted = {0};
        onRollback(transaction, () -> refundLink(inserted[0]));
        int paid = chargeForLink(accepted);
        if (paid <= 0) {
            return 0;
        }
        inserted[0] = buffer.insert(aspect, paid, transaction);
        refundLink(paid - inserted[0]);
        return inserted[0];
    }

    public int previewInsertFromLink(Holder<IAspect> aspect, int amount) {
        return aspect == null || !canTransfer() ? 0 : buffer.previewInsert(aspect, amount);
    }

    @Override
    public int extract(Holder<IAspect> aspect, int amount, TransactionContext transaction) {
        return 0;
    }

    @Override
    public AspectList contents() {
        return buffer.contents();
    }

    @Override
    public long contentRevision() {
        return buffer.revision();
    }

    public int buffered(Holder<IAspect> aspect) {
        return buffer.buffered(aspect);
    }


    public @Nullable Component addLinkedReceiver(BlockPos receiver) {
        return links.add(receiver);
    }

    public void removeLinkedReceiver(BlockPos receiver) {
        links.remove(receiver);
    }

    public boolean isLinkedReceiver(BlockPos receiver) {
        return links.contains(receiver);
    }

    public int linkedReceiverCount() {
        return links.count();
    }

    public List<BlockPos> linkedReceivers() {
        return links.all();
    }

    public boolean pruneDeadReceivers() {
        return links.pruneDead();
    }

    public int takeForLink(Holder<IAspect> aspect, int amount, TransactionContext transaction) {
        if (aspect == null || amount <= 0 || !getMainNode().isActive()) {
            return 0;
        }
        MEStorage storage = networkStorage();
        if (storage == null) {
            return 0;
        }
        AEssentiaKey key = AEssentiaKey.of(aspect);
        if (key == null) {
            return 0;
        }
        long available = storage.extract(key, amount, Actionable.SIMULATE, actionSource);
        if (available <= 0) {
            return 0;
        }
        int[] moved = {0};
        onRollback(transaction, () -> {
            if (moved[0] > 0) {
                long returned = storage.insert(key, moved[0], Actionable.MODULATE,
                        new EssentiaBusActionSource(refundSource));
                if (returned < moved[0] && level != null) {
                    var drops = new java.util.ArrayList<net.minecraft.world.item.ItemStack>();
                    key.addDrops(moved[0] - returned, drops, level, worldPosition);
                    for (var stack : drops) {
                        Block.popResource(level, worldPosition, stack);
                    }
                }
                refundLink(moved[0]);
            }
        });
        int wanted = chargeForLink((int) Math.min(available, amount));
        if (wanted <= 0) {
            return 0;
        }
        moved[0] = (int) storage.extract(key, wanted, Actionable.MODULATE, new EssentiaBusActionSource(actionSource));
        refundLink(wanted - moved[0]);
        if (moved[0] > 0) {
            setChanged();
        }
        return moved[0];
    }

    public int previewTakeForLink(Holder<IAspect> aspect, int amount) {
        if (aspect == null || amount <= 0 || !getMainNode().isActive()) {
            return 0;
        }
        MEStorage storage = networkStorage();
        if (storage == null) {
            return 0;
        }
        AEssentiaKey key = AEssentiaKey.of(aspect);
        if (key == null) {
            return 0;
        }
        long available = storage.extract(key, amount, Actionable.SIMULATE, actionSource);
        return (int) Math.min(available, Integer.MAX_VALUE);
    }

    @Override
    public double getAECurrentPower() {
        return cacheAE;
    }

    @Override
    public double getAEMaxPower() {
        return AE_CACHE;
    }

    @Override
    public boolean isAEPublicPowerStorage() {
        return false;
    }

    @Override
    public AccessRestriction getPowerFlow() {
        return AccessRestriction.NO_ACCESS;
    }

    @Override
    public double injectAEPower(double amount, Actionable mode) {
        return amount;
    }

    @Override
    public double extractAEPower(double amount, Actionable mode, PowerMultiplier multiplier) {
        return 0;
    }

    private static void onRollback(TransactionContext transaction, Runnable refund) {
        new SnapshotJournal<Boolean>() {
            @Override
            protected Boolean createSnapshot() {
                return Boolean.TRUE;
            }

            @Override
            protected void revertToSnapshot(Boolean ignored) {
                refund.run();
            }
        }.updateSnapshots(transaction);
    }

    private void refundLink(int units) {
        if (units > 0) {
            pendingEnergyRefund += PowerMultiplier.CONFIG.multiply(units * AE_PER_ESSENTIA);
            retryEnergyRefund();
            setChanged();
        }
    }

    private void retryEnergyRefund() {
        if (pendingEnergyRefund <= 0) {
            return;
        }
        double retained = Math.min(Math.max(0, AE_CACHE - cacheAE),
                PowerMultiplier.CONFIG.divide(pendingEnergyRefund));
        cacheAE += retained;
        pendingEnergyRefund -= PowerMultiplier.CONFIG.multiply(retained);
        IEnergyService energy = networkEnergy();
        if (energy != null && pendingEnergyRefund > 0) {
            pendingEnergyRefund = energy.injectPower(pendingEnergyRefund, Actionable.MODULATE);
        }
        setChanged();
    }

    private void fillCache() {
        if (cacheAE >= AE_CACHE) {
            return;
        }
        IEnergyService energy = networkEnergy();
        if (energy == null) {
            return;
        }
        cacheAE += energy.extractAEPower(AE_CACHE - cacheAE, Actionable.MODULATE,
                PowerMultiplier.CONFIG);
    }

    private int chargeForLink(int units) {
        IEnergyService energy = networkEnergy();
        if (energy == null) {
            return 0;
        }
        int paid = 0;
        while (paid < units) {
            double offered = energy.extractAEPower(AE_PER_ESSENTIA, Actionable.SIMULATE,
                    PowerMultiplier.CONFIG);
            double shortfall = AE_PER_ESSENTIA - offered;
            if (shortfall > cacheAE) {
                break;
            }
            if (offered > 0) {
                double extracted = energy.extractAEPower(offered, Actionable.MODULATE, PowerMultiplier.CONFIG);
                shortfall = AE_PER_ESSENTIA - extracted;
                if (shortfall > cacheAE) {
                    pendingEnergyRefund += PowerMultiplier.CONFIG.multiply(extracted);
                    retryEnergyRefund();
                    break;
                }
            }
            cacheAE -= shortfall;
            paid++;
        }
        return paid;
    }

    boolean canTransfer() {
        return getMainNode().isActive();
    }

    private @Nullable IGrid networkGrid() {
        IGridNode node = getMainNode().getNode();
        return node == null ? null : node.getGrid();
    }

    boolean refundUndelivered(Map<Holder<IAspect>, Integer> pending, Set<Holder<IAspect>> requested) {
        if (pending.isEmpty() || !getMainNode().isActive()) {
            return false;
        }
        MEStorage storage = networkStorage();
        if (storage == null) {
            return false;
        }
        boolean changed = false;
        var entries = pending.entrySet().iterator();
        while (entries.hasNext()) {
            var entry = entries.next();
            if (requested.contains(entry.getKey())) {
                continue;
            }
            AEssentiaKey key = AEssentiaKey.of(entry.getKey());
            if (key == null) {
                continue;
            }
            int amount = entry.getValue();
            long accepted = storage.insert(key, amount, Actionable.MODULATE, refundSource);
            if (accepted == amount) {
                entries.remove();
            } else if (accepted > 0) {
                entry.setValue(amount - (int) accepted);
            }
            if (accepted > 0) {
                refundLink((int) accepted);
                changed = true;
            }
        }
        return changed;
    }

    private @Nullable MEStorage networkStorage() {
        IGrid grid = networkGrid();
        if (grid == null) {
            return null;
        }
        IStorageService service =
                grid.getService(IStorageService.class);
        return service == null ? null : service.getInventory();
    }

    private @Nullable IEnergyService networkEnergy() {
        IGrid grid = networkGrid();
        return grid == null ? null : grid.getService(IEnergyService.class);
    }


    @Override
    public void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("LinkedReceivers", Codec.LONG.listOf(),
                links.all().stream().map(BlockPos::asLong).toList());
        output.putDouble("CacheAE", cacheAE);
        output.putDouble("PendingEnergyRefund", pendingEnergyRefund);
        if (buffer.hasPendingDelivery()) {
            output.store("PendingDelivery", AspectList.CODEC, buffer.pendingContents());
        }
        if (!buffer.isEmpty()) {
            output.store("Buffer", AspectList.CODEC, buffer.contents());
        }
    }

    @Override
    public void loadTag(ValueInput input) {
        super.loadTag(input);
        List<BlockPos> positions = input.read("LinkedReceivers", Codec.LONG.listOf()).orElse(List.of())
                .stream().map(BlockPos::of).toList();
        links.replace(positions);
        links.updateIdlePower();
        cacheAE = input.getDoubleOr("CacheAE", 0.0D);
        pendingEnergyRefund = Math.max(0, input.getDoubleOr("PendingEnergyRefund", 0.0D));
        buffer.restorePending(input.read("PendingDelivery", AspectList.CODEC).orElse(AspectList.EMPTY));
        buffer.restore(input.read("Buffer", AspectList.CODEC).orElse(AspectList.EMPTY));
    }
}
