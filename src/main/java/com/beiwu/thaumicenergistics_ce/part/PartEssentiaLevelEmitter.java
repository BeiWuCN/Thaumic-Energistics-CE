package com.beiwu.thaumicenergistics_ce.part;

import appeng.api.config.Settings;
import appeng.api.config.YesNo;
import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.IGrid;
import appeng.api.networking.IStackWatcher;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.networking.crafting.ICraftingWatcherNode;
import appeng.api.networking.storage.IStorageWatcherNode;
import appeng.api.parts.IPartItem;
import appeng.api.parts.IPartModel;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.util.IConfigManagerBuilder;
import appeng.core.definitions.AEItems;
import appeng.helpers.IConfigInvHost;
import appeng.items.parts.PartModels;
import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuLocators;
import appeng.parts.PartModel;
import appeng.parts.automation.AbstractLevelEmitterPart;
import appeng.util.ConfigInventory;
import java.util.List;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.phys.Vec3;
import com.beiwu.thaumicenergistics_ce.ThEIds;
import com.beiwu.thaumicenergistics_ce.registry.TECEMenuTypes;
import com.beiwu.thaumicenergistics_ce.integration.ae2.AEssentiaKey;
import com.beiwu.thaumicenergistics_ce.integration.ae2.AEssentiaKeyType;

/**
 * 源质标准发信器：跟随网络持有某个要素多少的红石信号。
 * 红石、上报值、升级槽位与点亮状态的流式同步都来自 AE2 的发信器部件。
 * 监视走网格的存储监视器，不逐 tick 轮询，AE2 已经缓存了网络内容。
 * 该数值是网络总量，挂在存储总线上的罐子也计入。
 * <p>插了合成卡就换成另一套判据：{@link #hasDirectOutput()} 让阈值与红石模式失效，
 * 红石由 {@code ICraftingService#isRequesting} 决定——正在合成这个要素就亮；
 * 再把 {@code CRAFT_VIA_REDSTONE} 打开时，{@link #getEmitableItems()} 把过滤槽里的要素
 * 登记成可凭空产出，自动合成能拿它当无输入配方的产出目标。两套分支都照抄 AE2 的
 * {@code StorageLevelEmitterPart}，否则同一个界面在两种模组里行为不同。
 */
public class PartEssentiaLevelEmitter extends AbstractLevelEmitterPart implements IConfigInvHost, ICraftingProvider {

    @PartModels
    public static final ResourceLocation MODEL_BASE_OFF = ThEIds.id("parts/essentia_level_emitter_base_off");

    @PartModels
    public static final ResourceLocation MODEL_BASE_ON = ThEIds.id("parts/essentia_level_emitter_base_on");

    @PartModels
    public static final ResourceLocation MODEL_STATUS_OFF = ThEIds.id("parts/essentia_level_emitter_status_off");

    @PartModels
    public static final ResourceLocation MODEL_STATUS_ON = ThEIds.id("parts/essentia_level_emitter_status_on");

    @PartModels
    public static final ResourceLocation MODEL_STATUS_HAS_CHANNEL =
            ThEIds.id("parts/essentia_level_emitter_status_has_channel");

    public static final List<ResourceLocation> MODEL_LOCATIONS = List.of(
            MODEL_BASE_OFF, MODEL_BASE_ON, MODEL_STATUS_OFF, MODEL_STATUS_ON, MODEL_STATUS_HAS_CHANNEL);

    private static final PartModel MODELS_OFF_OFF = new PartModel(MODEL_BASE_OFF, MODEL_STATUS_OFF);
    private static final PartModel MODELS_OFF_ON = new PartModel(MODEL_BASE_OFF, MODEL_STATUS_ON);
    private static final PartModel MODELS_OFF_HAS_CHANNEL =
            new PartModel(MODEL_BASE_OFF, MODEL_STATUS_HAS_CHANNEL);
    private static final PartModel MODELS_ON_OFF = new PartModel(MODEL_BASE_ON, MODEL_STATUS_OFF);
    private static final PartModel MODELS_ON_ON = new PartModel(MODEL_BASE_ON, MODEL_STATUS_ON);
    private static final PartModel MODELS_ON_HAS_CHANNEL = new PartModel(MODEL_BASE_ON, MODEL_STATUS_HAS_CHANNEL);

    private static final double IDLE_POWER = 0.5;

    private final ConfigInventory config = ConfigInventory.configTypes(1)
            .supportedTypes(Set.of(AEssentiaKeyType.INSTANCE))
            .changeListener(this::onConfigChanged)
            .build();

    private IStackWatcher storageWatcher;
    private IStackWatcher craftingWatcher;

    private final IStorageWatcherNode watcherNode = new IStorageWatcherNode() {
        @Override
        public void updateWatcher(IStackWatcher newWatcher) {
            storageWatcher = newWatcher;
            configureWatchers();
        }

        @Override
        public void onStackChange(AEKey what, long amount) {
            if (what.equals(getConfiguredKey())) {
                lastReportedValue = amount;
                updateState();
            }
        }
    };

    private final ICraftingWatcherNode craftingWatcherNode = new ICraftingWatcherNode() {
        @Override
        public void updateWatcher(IStackWatcher newWatcher) {
            craftingWatcher = newWatcher;
            configureWatchers();
        }

        @Override
        public void onRequestChange(AEKey what) {
            // 合成单发出或收尾时才回调，这正是红石该翻面的时刻。
            updateState();
        }

        @Override
        public void onCraftableChange(AEKey what) {
            // 可合成清单变了不改红石：判据是“有没有在途合成”，不是“能不能合成”。
        }
    };

    public PartEssentiaLevelEmitter(IPartItem<?> partItem) {
        super(partItem);
        getMainNode().setIdlePowerUsage(IDLE_POWER);
        getMainNode().addService(IStorageWatcherNode.class, watcherNode);
        getMainNode().addService(ICraftingWatcherNode.class, craftingWatcherNode);
        getMainNode().addService(ICraftingProvider.class, this);
    }

    // 合成卡的两种模式都由这条设置切换，基类没登记它，菜单与界面就取不到值。
    @Override
    protected void registerSettings(IConfigManagerBuilder builder) {
        super.registerSettings(builder);
        builder.registerSetting(Settings.CRAFT_VIA_REDSTONE, YesNo.NO);
    }

    private boolean hasCraftingCard() {
        return isUpgradedWith(AEItems.CRAFTING_CARD);
    }

    // 基类在卡进出槽时调这里：不重算监视器，插上或拔掉卡发信器会卡在旧判据上。
    @Override
    public void upgradesChanged() {
        configureWatchers();
    }

    public AEssentiaKey getConfiguredKey() {
        AEKey key = config.getKey(0);
        return key instanceof AEssentiaKey essentia ? essentia : null;
    }

    @Override
    public ConfigInventory getConfig() {
        return config;
    }

    private void onConfigChanged() {
        configureWatchers();
        if (getHost() != null) {
            getHost().markForSave();
        }
    }

    public long getCurrentLevel() {
        return lastReportedValue;
    }

    @Override
    protected void configureWatchers() {
        AEssentiaKey key = getConfiguredKey();
        boolean crafting = hasCraftingCard();
        if (storageWatcher != null) {
            storageWatcher.reset();
            if (!crafting && key != null) {
                storageWatcher.add(key);
            }
        }
        if (craftingWatcher != null) {
            craftingWatcher.reset();
            if (crafting && key != null) {
                craftingWatcher.add(key);
            }
        }
        // 让合成服务重读一遍 getEmitableItems：卡与设置都藏在那个方法后面。
        ICraftingProvider.requestUpdate(getMainNode());
        if (!crafting) {
            // 立刻询问，不等：没变化的网络在变动之前不会上报。
            getMainNode().ifPresent(this::updateReportingValue);
        }
        updateState();
    }

    private void updateReportingValue(IGrid grid) {
        AEssentiaKey key = getConfiguredKey();
        if (key == null) {
            lastReportedValue = 0;
            return;
        }
        KeyCounter cached = grid.getStorageService().getCachedInventory();
        lastReportedValue = cached.get(key);
    }

    @Override
    protected boolean hasDirectOutput() {
        return hasCraftingCard();
    }

    @Override
    protected boolean getDirectOutput() {
        IGrid grid = getMainNode().getGrid();
        AEssentiaKey key = getConfiguredKey();
        if (grid == null || key == null) {
            return false;
        }
        return grid.getCraftingService().isRequesting(key);
    }

    // 这个部件不出配方，只声明“要素由我产出”，所以没有样板，也不接推送。
    @Override
    public List<IPatternDetails> getAvailablePatterns() {
        return List.of();
    }

    @Override
    public boolean pushPattern(IPatternDetails patternDetails, KeyCounter[] inputHolder) {
        return false;
    }

    @Override
    public boolean isBusy() {
        return true;
    }

    // CRAFT_VIA_REDSTONE 打开时把配置槽里的要素登记成可凭空产出：自动合成会为它留一条
    // 无输入配方的产出路径，等红石点着外部机器、产物进网才收尾。
    @Override
    public Set<AEKey> getEmitableItems() {
        AEssentiaKey key = getConfiguredKey();
        if (key == null
                || !hasCraftingCard()
                || getConfigManager().getSetting(Settings.CRAFT_VIA_REDSTONE) != YesNo.YES) {
            return Set.of();
        }
        return Set.of(key);
    }

    // AE2 的部件基类不声明这个方法，只有终端那一支有：这里不是重写。
    public MenuType<?> getMenuType(Player player) {
        return TECEMenuTypes.ESSENTIA_LEVEL_EMITTER.get();
    }

    // 配置项只能在这个界面里填：没有它，阈值永远是空、上报值永远是 0。
    @Override
    public boolean onUseWithoutItem(Player player, Vec3 pos) {
        if (!super.onUseWithoutItem(player, pos) && !player.level().isClientSide) {
            MenuOpener.open(getMenuType(player), player, MenuLocators.forPart(this));
        }
        return true;
    }

    @Override
    public IPartModel getStaticModels() {
        boolean lit = isLevelEmitterOn();
        if (getMainNode().isActive()) {
            return lit ? MODELS_ON_HAS_CHANNEL : MODELS_OFF_HAS_CHANNEL;
        }
        if (isPowered()) {
            return lit ? MODELS_ON_ON : MODELS_OFF_ON;
        }
        return lit ? MODELS_ON_OFF : MODELS_OFF_OFF;
    }

    @Override
    public void readFromNBT(CompoundTag data, HolderLookup.Provider registries) {
        super.readFromNBT(data, registries);
        config.readFromChildTag(data, "config", registries);
    }

    @Override
    public void writeToNBT(CompoundTag data, HolderLookup.Provider registries) {
        super.writeToNBT(data, registries);
        config.writeToChildTag(data, "config", registries);
    }

    // 只登记了一张合成卡，槽位多出来的会变成插不进任何东西的空槽。
    @Override
    public int getUpgradeSlots() {
        return 1;
    }
}
