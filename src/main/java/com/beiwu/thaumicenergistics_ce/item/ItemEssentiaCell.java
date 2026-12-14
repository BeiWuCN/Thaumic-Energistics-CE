package com.beiwu.thaumicenergistics_ce.item;

import appeng.api.config.Actionable;
import appeng.api.config.FuzzyMode;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.IBasicCellItem;
import appeng.api.upgrades.IUpgradeInventory;
import appeng.api.upgrades.UpgradeInventories;
import appeng.core.localization.PlayerMessages;
import appeng.items.contents.CellConfig;
import appeng.me.cells.BasicCellInventory;
import appeng.recipes.game.StorageCellDisassemblyRecipe;
import appeng.util.ConfigInventory;
import appeng.util.InteractionUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergistics_ce.integration.ae2.AEssentiaKey;
import com.beiwu.thaumicenergistics_ce.integration.ae2.AEssentiaKeyType;

/**
 * 源质的存储组件：字节记账、分区、升级、NBT 和 tooltip 仍旧由 AE2 负责。
 * AE2 按本物品上报的键类型和字节预算建自己的 {@code BasicCellInventory}。
 * 容量沿用 AE2 的 1k/4k/16k/64k，每字节八个源质，即 8192/32768/131072/524288；
 * 每类型八个字节、63 种类型的上限，同样是 AE2 自己的规模数字。
 */
public class ItemEssentiaCell extends Item implements IBasicCellItem {

    public static final int UPGRADE_SLOTS = 3;

    private static final int BYTES_PER_TYPE = 8;

    private static final int MAX_TYPES = 63;

    private final String tier;
    private final int totalBytes;
    private final double idleDrain;

    private ItemEssentiaCell(Item.Properties properties, String tier, int kilobytes, double idleDrain) {
        super(properties.stacksTo(1));
        this.tier = tier;
        this.totalBytes = kilobytes * 1024;
        this.idleDrain = idleDrain;
    }

    public static ItemEssentiaCell create1k(Item.Properties properties) {
        return new ItemEssentiaCell(properties, "1k", 1, 0.5);
    }

    public static ItemEssentiaCell create4k(Item.Properties properties) {
        return new ItemEssentiaCell(properties, "4k", 4, 1.0);
    }

    public static ItemEssentiaCell create16k(Item.Properties properties) {
        return new ItemEssentiaCell(properties, "16k", 16, 1.5);
    }

    public static ItemEssentiaCell create64k(Item.Properties properties) {
        return new ItemEssentiaCell(properties, "64k", 64, 2.0);
    }

    public static ItemEssentiaCell create256k(Item.Properties properties) {
        return new ItemEssentiaCell(properties, "256k", 256, 2.5);
    }

    public static ItemEssentiaCell createMega(Item.Properties properties, int megabytes, double idleDrain) {
        if (megabytes <= 0 || megabytes > 256) throw new IllegalArgumentException("Invalid mega cell capacity");
        return new ItemEssentiaCell(properties, megabytes + "m", Math.multiplyExact(megabytes, 1024), idleDrain);
    }

    public static ItemEssentiaCell createCreative(Item.Properties properties) {
        return new ItemEssentiaCell(properties, "creative", Integer.MAX_VALUE / 1024, 0.0);
    }

    public String tier() {
        return tier;
    }

    // IBasicCellItem

    @Override
    public AEKeyType getKeyType() {
        return AEssentiaKeyType.INSTANCE;
    }

    @Override
    public int getBytes(ItemStack cellItem) {
        return totalBytes;
    }

    @Override
    public int getBytesPerType(ItemStack cellItem) {
        return BYTES_PER_TYPE;
    }

    @Override
    public int getTotalTypes(ItemStack cellItem) {
        return MAX_TYPES;
    }

    @Override
    public double getIdleDrain() {
        return idleDrain;
    }

    @Override
    public boolean isStorageCell(ItemStack stack) {
        return true;
    }

    /**
     * AE2 的元件工作台用这个判断能不能把元件放进它的 WORKBENCH_CELL 槽。
     * 源质元件只在本 mod 自己的工作台里编辑分区，返回 false 让 AE2 那张工作台拒收，
     * 免得两种工作台对同一份分区数据各写各的。
     */
    @Override
    public boolean isEditable(ItemStack stack) {
        return false;
    }

    /**
     * 不是源质的一律拒收。驱动器里的元件、接口填充的元件都走同一条路径，
     * 这个拒收是所有路径唯一必经之处。
     */
    @Override
    public boolean isBlackListed(ItemStack cellItem, AEKey requestedAddition) {
        return !(requestedAddition instanceof AEssentiaKey);
    }

    @Override
    public IUpgradeInventory getUpgrades(ItemStack stack) {
        return UpgradeInventories.forItem(stack, UPGRADE_SLOTS);
    }

    @Override
    public ConfigInventory getConfigInventory(ItemStack stack) {
        return CellConfig.create(Set.of(AEssentiaKeyType.INSTANCE), stack);
    }

    @Override
    public FuzzyMode getFuzzyMode(ItemStack stack) {
        return FuzzyMode.IGNORE_ALL;
    }

    @Override
    public void setFuzzyMode(ItemStack stack, FuzzyMode mode) {
    }

    @Override
    public void appendHoverText(
            ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        addCellInformationToTooltip(stack, tooltip);
    }

    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        return getCellTooltipImage(stack);
    }

    // ---- 拆解：与 AE2 的存储元件同一套手势与配方数据 ----

    /** 潜行 + 右键空中拆解，和 AE2 元件一样。 */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        boolean disassembled = disassemble(player.getItemInHand(hand), level, player, hand);
        return new InteractionResultHolder<>(disassembled ? InteractionResult.CONSUME : InteractionResult.PASS,
                player.getItemInHand(hand));
    }

    /** 潜行 + 右键方块同样拆解；不潜行就交回默认行为。 */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        return disassemble(stack, context.getLevel(), context.getPlayer(), context.getHand())
                ? InteractionResult.CONSUME
                : InteractionResult.PASS;
    }

    /**
     * 拆不拆得成由 {@code ae2:storage_cell_disassembly} 决定：产物写在那份配方里，
     * 没写拆解配方的等级（创造元件）自然不响应，本类不需要另一个开关。
     */
    private boolean disassemble(ItemStack stack, Level level, @Nullable Player player, InteractionHand hand) {
        if (level.isClientSide() || player == null || !InteractionUtil.isInAlternateUseMode(player)) {
            return false;
        }
        List<ItemStack> results = StorageCellDisassemblyRecipe.getDisassemblyResult(level, stack.getItem());
        if (results.isEmpty()) {
            return false;
        }
        var inventory = player.getInventory();
        if (player.getItemInHand(hand) != stack) {
            return false;
        }
        // 有内容就先别拆：外壳能重做，源质丢了找不回来。
        var cell = StorageCells.getCellInventory(stack, null);
        if (cell != null && !cell.getAvailableStacks().isEmpty()) {
            player.displayClientMessage(PlayerMessages.OnlyEmptyCellsCanBeDisassembled.text(), true);
            return false;
        }
        player.setItemInHand(hand, ItemStack.EMPTY);
        for (ItemStack result : results) {
            inventory.placeItemBackInInventory(result.copy());
        }
        // 升级卡属于元件不属于外壳，拆完退回玩家。
        getUpgrades(stack).forEach(inventory::placeItemBackInInventory);
        return true;
    }


    public static @Nullable ConfigInventory partitionOf(ItemStack stack) {
        return stack.getItem() instanceof ItemEssentiaCell cell ? cell.getConfigInventory(stack) : null;
    }

    public static List<ResourceLocation> partitionedAspects(ItemStack stack) {
        ConfigInventory inventory = partitionOf(stack);
        if (inventory == null) {
            return List.of();
        }
        List<ResourceLocation> aspects = new ArrayList<>();
        for (int slot = 0; slot < inventory.size(); slot++) {
            if (inventory.getKey(slot) instanceof AEssentiaKey key) {
                aspects.add(key.getId());
            }
        }
        return aspects;
    }

    public static boolean addPartition(ItemStack stack, ResourceLocation aspectId) {
        ConfigInventory inventory = partitionOf(stack);
        if (inventory == null) {
            return false;
        }
        AEssentiaKey key = AEssentiaKey.of(aspectId);
        for (int slot = 0; slot < inventory.size(); slot++) {
            if (key.equals(inventory.getKey(slot))) {
                return false;
            }
        }
        for (int slot = 0; slot < inventory.size(); slot++) {
            if (inventory.getKey(slot) == null) {
                inventory.insert(slot, key, 1, Actionable.MODULATE);
                return true;
            }
        }
        return false;
    }

    public static boolean removePartition(ItemStack stack, ResourceLocation aspectId) {
        ConfigInventory inventory = partitionOf(stack);
        if (inventory == null) {
            return false;
        }
        for (int slot = 0; slot < inventory.size(); slot++) {
            if (inventory.getKey(slot) instanceof AEssentiaKey key && key.getId().equals(aspectId)) {
                inventory.setStack(slot, null);
                return true;
            }
        }
        return false;
    }

    public static void clearPartition(ItemStack stack) {
        ConfigInventory inventory = partitionOf(stack);
        if (inventory != null) {
            inventory.clear();
        }
    }

    public static void partitionToContents(ItemStack stack) {
        ConfigInventory partition = partitionOf(stack);
        if (partition == null) {
            return;
        }
        BasicCellInventory cell = BasicCellInventory.createInventory(stack, null);
        if (cell == null) {
            return;
        }
        partition.clear();
        KeyCounter contents = new KeyCounter();
        cell.getAvailableStacks(contents);
        int slot = 0;
        for (var entry : contents) {
            if (slot >= partition.size()) {
                return;
            }
            if (entry.getKey() instanceof AEssentiaKey key) {
                partition.insert(slot++, key, 1, Actionable.MODULATE);
            }
        }
    }

    public static List<GenericStack> contentsOf(ItemStack stack) {
        BasicCellInventory cell = BasicCellInventory.createInventory(stack, null);
        if (cell == null) {
            return List.of();
        }
        KeyCounter counter = new KeyCounter();
        cell.getAvailableStacks(counter);
        List<GenericStack> contents = new ArrayList<>();
        for (var entry : counter) {
            contents.add(new GenericStack(entry.getKey(), entry.getLongValue()));
        }
        return contents;
    }
}
