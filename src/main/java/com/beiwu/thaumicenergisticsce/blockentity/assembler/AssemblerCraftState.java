package com.beiwu.thaumicenergisticsce.blockentity.assembler;

import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import com.beiwu.thaumicenergisticsce.recipe.arcane.ThEArcanePattern;

final class AssemblerCraftState {

    private static final String TAG_CRAFT_PRICE = "CraftPrice";
    private static final String TAG_CRAFT_CRYSTALS = "CraftCrystals";

    private boolean crafting;
    // After payment the held stack is the undelivered output, never the spent ingredients.
    private boolean delivering;

    boolean delivering() {
        return delivering;
    }

    void startDelivery(ItemStack output) {
        heldInputs.clear();
        heldInputs.add(output);
        delivering = true;
    }
    private int craftTicks;

    private @Nullable ThEArcanePattern currentPattern;

    private int craftPrice;
    private int[] craftRequired = new int[0];

    private List<ItemStack> craftCrystals = List.of();

    private final List<ItemStack> heldInputs = new ArrayList<>();

    private int stalledTicks;

    private @Nullable Component lastWait;

    private @Nullable Component lastRefusal;

    boolean isCrafting() {
        return crafting;
    }

    void setCrafting(boolean crafting) {
        this.crafting = crafting;
    }

    int craftTicks() {
        return craftTicks;
    }

    void setCraftTicks(int craftTicks) {
        this.craftTicks = craftTicks;
    }

    void addCraftTicks(int ticks) {
        craftTicks += ticks;
    }

    @Nullable ThEArcanePattern currentPattern() {
        return currentPattern;
    }

    void setCurrentPattern(@Nullable ThEArcanePattern currentPattern) {
        this.currentPattern = currentPattern;
    }

    int[] craftRequired() {
        return craftRequired;
    }

    int craftPrice() {
        return craftPrice;
    }

    void setCraftPrice(int craftPrice) {
        this.craftPrice = craftPrice;
    }

    List<ItemStack> craftCrystals() {
        return craftCrystals;
    }

    void setCraftCrystals(List<ItemStack> craftCrystals) {
        this.craftCrystals = craftCrystals;
    }

    List<ItemStack> heldInputs() {
        return heldInputs;
    }

    int stalledTicks() {
        return stalledTicks;
    }

    void noteStall(Component reason) {
        stalledTicks++;
        lastWait = reason;
    }

    void clearStall() {
        stalledTicks = 0;
    }

    @Nullable Component lastWait() {
        return lastWait;
    }

    @Nullable Component lastRefusal() {
        return lastRefusal;
    }

    void setLastRefusal(@Nullable Component lastRefusal) {
        this.lastRefusal = lastRefusal;
    }

    void reset() {
        delivering = false;
        crafting = false;
        craftTicks = 0;
        currentPattern = null;
        craftPrice = 0;
        craftRequired = new int[0];
        craftCrystals = List.of();
        lastWait = null;
        heldInputs.clear();
    }

    void begin(ThEArcanePattern pattern, int price, List<ItemStack> crystals, int[] required) {
        delivering = false;
        crafting = true;
        lastRefusal = null;
        lastWait = null;
        craftTicks = 0;
        stalledTicks = 0;
        currentPattern = pattern;
        craftPrice = price;
        craftCrystals = crystals;
        craftRequired = required == null ? new int[0] : required;
    }

    void readNbt(ValueInput input) {
        delivering = input.getBooleanOr("Delivering", false);
        crafting = input.getBooleanOr("Crafting", false);
        craftTicks = input.getIntOr("CraftTicks", 0);
        craftPrice = input.getIntOr(TAG_CRAFT_PRICE, 0);
        craftCrystals = readStacks(input, TAG_CRAFT_CRYSTALS);
        craftRequired = input.getIntArray("CraftRequired").orElse(new int[0]);
        heldInputs.clear();
        heldInputs.addAll(readStacks(input, "HeldInputs"));
    }

    void writeNbt(ValueOutput output) {
        output.putBoolean("Delivering", delivering);
        output.putBoolean("Crafting", crafting);
        output.putInt("CraftTicks", craftTicks);
        output.putInt(TAG_CRAFT_PRICE, craftPrice);
        output.store(TAG_CRAFT_CRYSTALS, ItemStack.CODEC.listOf(), craftCrystals);
        output.putIntArray("CraftRequired", craftRequired);
        output.store("HeldInputs", ItemStack.CODEC.listOf(), heldInputs);
    }

    private static List<ItemStack> readStacks(ValueInput input, String key) {
        List<ItemStack> saved = input.read(key, ItemStack.OPTIONAL_CODEC.listOf())
                .orElse(List.of());
        if (saved.isEmpty()) {
            return List.of();
        }
        List<ItemStack> stacks = new ArrayList<>(saved.size());
        for (ItemStack stack : saved) {
            if (!stack.isEmpty()) {
                stacks.add(stack);
            }
        }
        return List.copyOf(stacks);
    }

    void readSync(ValueInput input) {
        crafting = input.getBooleanOr("Crafting", false);
        craftTicks = input.getIntOr("CraftTicks", 0);
    }

    void writeSync(ValueOutput output) {
        output.putBoolean("Crafting", crafting);
        output.putInt("CraftTicks", craftTicks);
    }
}
