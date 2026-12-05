package com.beiwu.thaumicenergistics_ce.compat.thaumaturge;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.content.essentia.jar.BlockEntityJar;
import com.leclowndu93150.thaumaturge.content.item.PhialItem;
import com.leclowndu93150.thaumaturge.content.taint.item.EssentiaCrystalFactory;
import com.leclowndu93150.thaumaturge.content.taint.item.ItemEssentiaCrystal;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public final class TcRegistry {
    private TcRegistry() {}


    public static boolean isCrystal(ItemStack stack) {
        return !stack.isEmpty() && stack.is(TTItems.ESSENTIA_CRYSTAL.get());
    }

    public static @Nullable Holder<IAspect> crystalAspect(ItemStack stack) {
        return isCrystal(stack) ? ItemEssentiaCrystal.aspectOf(stack) : null;
    }

    public static net.minecraft.world.item.crafting.Ingredient crystalTransferIngredient(ItemStack template) {
        var component = template.get(TTDataComponents.CRYSTAL_ASPECT.get());
        return net.neoforged.neoforge.common.crafting.DataComponentIngredient.of(
                false, TTDataComponents.CRYSTAL_ASPECT.get(), component, template.getItem());
    }

    public static ItemStack crystalStack(Holder<IAspect> aspect, int count) {
        ItemStack stack = new ItemStack(TTItems.ESSENTIA_CRYSTAL.get(), Math.max(1, count));
        stack.set(TTDataComponents.CRYSTAL_ASPECT.get(), new AspectInstance(aspect, 1));
        return stack;
    }

    public static java.util.List<ItemStack> crystalIngredientVariants(
            net.minecraft.world.item.crafting.Ingredient ingredient,
            HolderLookup.@Nullable Provider registries) {
        var blank = new ItemStack(TTItems.ESSENTIA_CRYSTAL.get());
        if (registries == null || !ingredient.test(blank)) {
            return java.util.List.of();
        }
        return registries.lookup(IAspect.REGISTRY_KEY).stream()
                .flatMap(net.minecraft.core.HolderLookup.RegistryLookup::listElements)
                .map(aspect -> crystalStack(aspect, 1))
                .filter(ingredient::test)
                .toList();
    }

    public static ItemStack crystalFor(Holder<IAspect> aspect, int amount) {
        return EssentiaCrystalFactory.of(aspect, amount);
    }


    public static boolean isThaumonomicon(ItemStack stack) {
        return stack.is(TTItems.THAUMONOMICON.get());
    }

    public static boolean isEssentiaContainer(ItemStack stack) {
        return !stack.isEmpty()
                && !stack.is(TTItems.JAR_VOID.get())
                && !stack.is(TTItems.ESSENTIA_CRYSTAL.get())
                && !stack.is(TTItems.MANA_BEAN.get())
                && stack.getCapability(com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities.CONTAINER) != null;
    }

    public static int capacityOf(ItemStack stack) {
        if (isPhial(stack)) {
            return phialCapacity();
        }
        if (stack.getItem() instanceof net.minecraft.world.item.BlockItem blockItem
                && blockItem.getBlock() instanceof com.leclowndu93150.thaumaturge.api.essentia.IEssentiaJar jar) {
            return jar.jarCapacity();
        }
        return 0;
    }

    public static ItemStack detachJarLabels(ItemStack jar) {
        if (jar.remove(TTDataComponents.ASPECT_FILTER.get()) == null) {
            return ItemStack.EMPTY;
        }
        return jarLabels(jar.getCount());
    }

    public static ItemStack jarLabels(int count) {
        return new ItemStack(TTItems.LABEL.get(), count);
    }

    public static boolean isPhial(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof PhialItem;
    }

    public static int jarCapacity() {
        return BlockEntityJar.CAPACITY;
    }

    public static int phialCapacity() {
        return PhialItem.BASE_AMOUNT;
    }

    public static ItemStack filledPhial(Holder<IAspect> aspect, int amount) {
        return PhialItem.makeFilled(aspect, amount);
    }

    public static ItemStack emptyPhials(int count) {
        return new ItemStack(TTItems.PHIAL.get(), count);
    }


    public static boolean isJarBrain(ItemStack stack) {
        return !stack.isEmpty() && stack.is(TTItems.JAR_BRAIN.get());
    }

    public static SoundEvent jarBrainPlaceSound() {
        return TTBlocks.JAR_BRAIN.get().defaultBlockState().getSoundType().getPlaceSound();
    }

    public static ItemStack jarBrainStack() {
        return new ItemStack(TTItems.JAR_BRAIN.get());
    }

    public static ItemStack emptyJarStack() {
        return new ItemStack(TTItems.JAR_NORMAL.get());
    }

    public static ItemStack zombieBrainStack() {
        return new ItemStack(TTItems.BRAIN.get());
    }
}
