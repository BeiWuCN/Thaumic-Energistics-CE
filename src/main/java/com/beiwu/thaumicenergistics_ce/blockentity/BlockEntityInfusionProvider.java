package com.beiwu.thaumicenergistics_ce.blockentity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.HolderLookup;

import appeng.api.config.Actionable;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IGridNodeListener;
import appeng.api.networking.security.IActionSource;
import appeng.api.networking.storage.IStorageService;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import appeng.blockentity.grid.AENetworkedBlockEntity;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.IAspectSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import com.beiwu.thaumicenergistics_ce.block.BlockInfusionProvider;
import com.beiwu.thaumicenergistics_ce.registry.TECEBlockEntities;
import com.beiwu.thaumicenergistics_ce.integration.ae2.AEssentiaKey;

/**
 * 注魔供应器：让注魔祭坛直接从 ME 网络抽源质。
 * 没有缓冲：方块是网络的一扇窗，不是罐子；{@link #getAspects()} 答空，管道就不会把它当容器抽。
 * 经 {@link #drain} 的取出是全有或全无：部分取出放回去并报失败。
 */
public class BlockEntityInfusionProvider extends AENetworkedBlockEntity implements IAspectSource {

    private static final double IDLE_POWER = 5.0;

    private final IActionSource actionSource = IActionSource.ofMachine(this);

    public BlockEntityInfusionProvider(BlockPos pos, BlockState state) {
        super(TECEBlockEntities.INFUSION_PROVIDER.get(), pos, state);
        getMainNode().setIdlePowerUsage(IDLE_POWER);
    }

    // ------------------------------------------------------------------
    // IAspectSource
    // ------------------------------------------------------------------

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
        if (current.hasProperty(BlockInfusionProvider.LIT)
                && current.getValue(BlockInfusionProvider.LIT) != active) {
            level.setBlock(worldPosition, current.setValue(BlockInfusionProvider.LIT, active), Block.UPDATE_ALL);
        }
    }

    @Override
    public AspectList getAspects() {
        return AspectList.EMPTY;
    }

    @Override
    public void setAspects(AspectList aspects) {
    }

    @Override
    public boolean accepts(Holder<IAspect> aspect) {
        return false;
    }

    /** 收下 0：本方块不存源质（{@link #accepts} 恒 false），说全收会替调用方把源质删掉。 */
    @Override
    public int fill(Holder<IAspect> aspect, int amount) {
        return 0;
    }

    @Override
    public boolean drain(Holder<IAspect> aspect, int amount) {
        if (aspect == null || amount <= 0 || !getMainNode().isActive()) {
            return false;
        }
        MEStorage storage = networkStorage();
        if (storage == null) {
            return false;
        }
        AEssentiaKey key = AEssentiaKey.of(aspect);
        if (key == null) {
            return false;
        }

        long available = storage.extract(key, amount, Actionable.SIMULATE, actionSource);
        if (available < amount) {
            return false;
        }
        long taken = storage.extract(key, amount, Actionable.MODULATE,
                new com.beiwu.thaumicenergistics_ce.integration.ae2.bus.EssentiaBusActionSource(actionSource));
        if (taken < amount) {
            // 两次调用之间网络变了：把真取出的那部分放回去，不会有东西丢。
            if (taken > 0) {
                long returned = storage.insert(key, taken, Actionable.MODULATE,
                        new com.beiwu.thaumicenergistics_ce.integration.ae2.bus.EssentiaBusActionSource(actionSource));
                if (returned < taken && level != null) {
                    var recovered = new java.util.ArrayList<net.minecraft.world.item.ItemStack>();
                    key.addDrops(taken - returned, recovered, level, worldPosition);
                    for (var stack : recovered) {
                        Block.popResource(level, worldPosition, stack);
                    }
                }
            }
            return false;
        }
        setChanged();
        return true;
    }

    /**
     * 覆写而不是吃默认实现，默认实现读 {@link #getAspects()}：那个方法故意答空，
     * 好让管道不把这个方块当罐子抽；默认实现读它就会向祭坛自己的搜索报零。
     */
    @Override
    public int getSourcePriority() {
        // Thaumaturge drains from higher-priority sources first.
        return Integer.MIN_VALUE;
    }

    @Override
    public int amountOf(Holder<IAspect> aspect) {
        if (aspect == null || !getMainNode().isActive()) {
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
        long available = storage.extract(key, Long.MAX_VALUE, Actionable.SIMULATE, actionSource);
        return (int) Math.min(available, Integer.MAX_VALUE);
    }

    @Override
    public boolean isBlocked() {
        return false;
    }

    public MEStorage networkStorage() {
        IGridNode node = getMainNode().getNode();
        if (node == null) {
            return null;
        }
        IGrid grid = node.getGrid();
        if (grid == null) {
            return null;
        }
        IStorageService service = grid.getService(IStorageService.class);
        return service == null ? null : service.getInventory();
    }

    public KeyCounter visibleEssentia() {
        KeyCounter counter = new KeyCounter();
        MEStorage storage = networkStorage();
        if (storage == null) {
            return counter;
        }
        KeyCounter all = new KeyCounter();
        storage.getAvailableStacks(all);
        for (var entry : all) {
            AEKey key = entry.getKey();
            if (key instanceof AEssentiaKey) {
                counter.add(key, entry.getLongValue());
            }
        }
        return counter;
    }

    // ------------------------------------------------------------------
    // 持久化
    // ------------------------------------------------------------------

    @Override
    public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
    }
}
