package com.beiwu.thaumicenergistics_ce.blockentity.assembler;

import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import appeng.api.crafting.IPatternDetails;
import appeng.api.implementations.blockentities.ICraftingMachine;
import appeng.api.implementations.blockentities.PatternContainerGroup;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.networking.security.IActionHost;
import appeng.api.networking.security.IActionSource;
import appeng.api.networking.ticking.IGridTickable;
import appeng.api.networking.ticking.TickRateModulation;
import appeng.api.networking.ticking.TickingRequest;
import appeng.api.stacks.KeyCounter;
import appeng.api.util.AECableType;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import java.util.UUID;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergistics_ce.recipe.arcane.ThEArcanePattern;
import com.beiwu.thaumicenergistics_ce.block.ThEBaseBlockEntity;
import com.beiwu.thaumicenergistics_ce.registry.MachineMenus;
import com.beiwu.thaumicenergistics_ce.registry.TECEBlockEntities;

public class BlockEntityArcaneAssembler extends ThEBaseBlockEntity
        implements IInWorldGridNodeHost, IActionHost, IGridTickable, ICraftingProvider, ICraftingMachine {

    public static final int CORE_SLOT = 0;
    public static final int PATTERN_SLOT_START = 1;
    public static final int PATTERN_SLOT_COUNT = 21;
    public static final int PATTERN_SLOT_END = PATTERN_SLOT_START + PATTERN_SLOT_COUNT - 1;
    public static final int TARGET_SLOT = PATTERN_SLOT_END + 1;
    public static final int GEAR_SLOT_START = TARGET_SLOT + 1;
    public static final int GEAR_SLOT_COUNT = 4;
    public static final int PREVIEW_SLOT_START = GEAR_SLOT_START + GEAR_SLOT_COUNT;
    public static final int PREVIEW_SLOT_COUNT = 9;
    public static final int UPGRADE_SLOT_START = PREVIEW_SLOT_START + PREVIEW_SLOT_COUNT;
    public static final int UPGRADE_SLOT_COUNT = AssemblerUpgrades.MAX_SPEED_UPGRADES + 1;
    public static final int SLOT_COUNT = UPGRADE_SLOT_START + UPGRADE_SLOT_COUNT;

    public static final List<ResourceKey<IAspect>> PRIMALS = TTAspects.PRIMALS;

    final SimpleContainer inventory = new AssemblerInventoryLayout(this::onInventoryChanged);
    private final AssemblerCraftParts craftParts = new AssemblerCraftParts(this);

    final IManagedGridNode mainNode;
    final IActionSource actionSource;
    boolean active;
    boolean suppressNotify;

    final AssemblerCraftState craft;
    final AssemblerDisplaySync displaySync;
    final AssemblerVisSource vis;
    final AssemblerUpgrades upgrades;
    final AssemblerPatternCache patternCache;

    AssemblerCraftJob craftJob() { return craftParts.job(); }

    AssemblerCraftRunner craftRunner() { return craftParts.runner(); }

    public BlockEntityArcaneAssembler(BlockPos pos, BlockState state) {
        super(TECEBlockEntities.ARCANE_ASSEMBLER.get(), pos, state);

        this.displaySync = new AssemblerDisplaySync(this);
        this.craft = new AssemblerCraftState();
        this.vis = new AssemblerVisSource(this);
        this.upgrades = new AssemblerUpgrades(this);
        this.patternCache = new AssemblerPatternCache(this);

        this.mainNode = AssemblerGridNode.create(this);
        this.actionSource = IActionSource.ofMachine(this);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        AssemblerNodeListener.attach(this);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        AssemblerNodeListener.detach(this);
    }

    public void dropContents() { AssemblerContents.drop(this); }

    public static boolean isPlayerOwned(int slot) {
        return !AssemblerDisplaySync.isMachineOwned(slot);
    }

    public SimpleContainer getInventory() { return inventory; }
    public boolean isCrafting() { return craft.isCrafting(); }
    public boolean isActive() { return active; }
    public int getCraftVisLimit() { return vis.craftLimit(); }
    public int getAspectCapacity() { return vis.aspectCapacity(); }
    public int getBufferedVis() { return vis.bufferedVis(); }
    public int getAspectVis(int index) { return vis.aspectVis(index); }

    public float getAuraAround() { return vis.auraAround(); }
    public int getAuraCapacity() { return vis.auraCapacity(); }
    public int getCraftTicks() { return craft.craftTicks(); }
    public int getTicksPerCraft() { return upgrades.ticksPerCraft(); }
    public ItemStack previewStack() { return displaySync.previewStack(); }
    public @Nullable Component waitReason() { return craft.isCrafting() ? craft.lastWait() : null; }
    public @Nullable Component refusalReason() { return craft.lastRefusal(); }

    public AssemblerUpgrades upgrades() { return upgrades; }

    public float getCraftProgress() {
        int total = upgrades.ticksPerCraft();
        return craft.isCrafting() && total > 0 ? Math.min(1.0F, (float) craft.craftTicks() / total)
                : 0.0F;
    }

    public int craftCost(ThEArcanePattern pattern) { return craftJob().craftCost(pattern); }

    @Override
    public @Nullable IGridNode getGridNode(Direction dir) { return mainNode.getNode(); }

    @Override
    public @Nullable IGridNode getActionableNode() { return mainNode.getNode(); }

    @Override
    public AECableType getCableConnectionType(Direction dir) { return AECableType.SMART; }

    @Override
    public TickingRequest getTickingRequest(IGridNode node) {
        return new TickingRequest(1, 20, false);
    }

    @Override
    public TickRateModulation tickingRequest(IGridNode node, int ticksSinceLast) {
        return AssemblerGridTick.advance(this, node, ticksSinceLast);
    }

    @Override
    public List<IPatternDetails> getAvailablePatterns() {
        patternCache.refresh();
        return patternCache.patterns();
    }

    @Nullable UUID cpuRequest;

    private boolean trackAcceptedCraft(boolean accepted) {
        if (accepted && getLevel() instanceof ServerLevel server) {
            cpuRequest = AssemblerCraftRequests.accepted(server);
            setChanged();
        }
        return accepted;
    }

    @Override
    public boolean pushPattern(IPatternDetails patternDetails, KeyCounter[] inputHolder) {
        return trackAcceptedCraft(craftJob().accept(patternDetails, inputHolder));
    }

    @Override
    public boolean isBusy() { return craft.isCrafting(); }

    @Override
    public PatternContainerGroup getCraftingMachineInfo() { return AssemblerGridNode.machineInfo(); }

    @Override
    public boolean acceptsPlans() { return !craft.isCrafting(); }

    @Override
    public boolean pushPattern(IPatternDetails patternDetails, KeyCounter[] inputs, Direction ejectionDirection) {
        return trackAcceptedCraft(craftJob().acceptFromMachine(patternDetails, inputs));
    }

    private void onInventoryChanged() {
        AssemblerInventoryWatcher.changed(this);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        AssemblerPersistence.load(this, input);
        cpuRequest = input.read("CpuRequest", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
    }

    public static int visBufferTarget() { return AssemblerVisPool.IDLE_TARGET; }

    public static int totalVisBufferCapacity() { return visBufferTarget(); }

    public static int aspectVisBufferCapacity() { return AssemblerVisPool.ASPECT_CAPACITY; }

    public @Nullable Short attachedVisSourceFrequency() {
        if (!(getLevel() instanceof net.minecraft.server.level.ServerLevel server)) return null;
        var source = AssemblerInterfaceFinder.attached(server, getBlockPos());
        return source == null ? null : source.getFrequency();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        AssemblerPersistence.save(this, output);
        if (cpuRequest != null) {
            output.store("CpuRequest", net.minecraft.core.UUIDUtil.CODEC, cpuRequest);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        displaySync.writeSync(output);
        return output.buildResult();
    }

    @Override
    public void handleUpdateTag(ValueInput input) {
        super.handleUpdateTag(input);
        displaySync.applySyncedState(input);
    }

    @Override
    public void onDataPacket(Connection net, ValueInput input) {
        AssemblerPersistence.applyPacket(this, input);
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        displaySync.refreshPatternSlots();
        upgrades.recalculateGearDiscount();
        return MachineMenus.arcaneAssembler(containerId, playerInventory, this);
    }

    public static void serverTick(
            Level level, BlockPos pos, BlockState state, BlockEntityArcaneAssembler assembler) {
        assembler.craftRunner().cancelIfRequested();
    }
    @Override
    public void preRemoveSideEffects(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        dropContents();
        super.preRemoveSideEffects(pos, state);
    }
}
