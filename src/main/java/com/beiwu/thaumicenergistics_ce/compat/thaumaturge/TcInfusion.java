package com.beiwu.thaumicenergistics_ce.compat.thaumaturge;

import com.beiwu.thaumicenergistics_ce.mixin.InfusionMatrixJobAccessor;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.content.infusion.BlockEntityInfusionMatrix;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionRecipe;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionStabilitySurvey;
import com.leclowndu93150.thaumaturge.registry.TTRecipeTypes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;

public final class TcInfusion {
    public static Class<BlockEntityInfusionMatrix> matrixType() {
        return BlockEntityInfusionMatrix.class;
    }

    private TcInfusion() {}



    public record Altar(boolean crafting, float stability, @Nullable AspectList remaining,
            @Nullable AspectList totalCost, ItemStack result, @Nullable Integer instability) {}

    public static @Nullable Altar altarAt(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof BlockEntityInfusionMatrix matrix) {
            var job = ((InfusionMatrixJobAccessor) (Object) matrix).tece$getJob();
            return new Altar(matrix.isCrafting(), matrix.stability(), matrix.remainingEssentia(),
                    job == null ? null : job.quotedEssentia(),
                    job == null ? ItemStack.EMPTY : job.result().copy(),
                    job == null ? null : job.instability());
        }
        return null;
    }

    public static @Nullable List<BlockPos> problemBlocks(Level level, BlockPos matrix) {
        return AltarProblemSurvey.find(level, matrix);
    }





    public static ItemStack centerIngredient(Level level, BlockPos matrix) {
        return level.getBlockEntity(matrix.below(2))
                instanceof com.leclowndu93150.thaumaturge.content.infusion.BlockEntityPedestal pedestal
                ? pedestal.getItem().copyWithCount(1) : ItemStack.EMPTY;
    }

    public static java.util.List<InfusionPreparation.IngredientIcon> runningIngredients(
            ServerLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof BlockEntityInfusionMatrix matrix)) return java.util.List.of();
        var access = (InfusionMatrixJobAccessor) (Object) matrix;
        var job = access.tece$getJob();
        if (job == null || job.ingredients().isEmpty()) return java.util.List.of();
        var input = access.tece$stagedInput(level);
        var available = input == null ? new java.util.ArrayList<ItemStack>()
                : new java.util.ArrayList<>(input.components());
        var ingredients = new java.util.ArrayList<InfusionPreparation.IngredientIcon>();
        boolean hasMissing = false;
        for (ItemStack required : job.ingredients()) {
            int slot = 0;
            while (slot < available.size() && !ItemStack.isSameItemSameComponents(required, available.get(slot))) {
                slot++;
            }
            boolean ready = slot < available.size();
            if (ready) {
                available.remove(slot);
            } else {
                hasMissing = true;
            }
            ingredients.add(new InfusionPreparation.IngredientIcon(required.copyWithCount(1), ready));
        }
        return hasMissing ? java.util.List.copyOf(ingredients) : java.util.List.of();
    }

    public static InfusionPreparation preparation(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof BlockEntityInfusionMatrix matrix)) {
            return InfusionPreparation.EMPTY;
        }
        var access = (InfusionMatrixJobAccessor) (Object) matrix;
        var input = access.tece$stagedInput(level);
        if (input == null || input.catalyst().isEmpty() && input.components().isEmpty()) {
            return InfusionPreparation.EMPTY;
        }
        InfusionPreparation.Candidate best = null;
        for (var holder : level.getServer().getRecipeManager().recipeMap().byType(TTRecipeTypes.INFUSION.get())) {
            InfusionRecipe recipe = holder.value();
            boolean catalyst = recipe.catalyst().test(input.catalyst());
            boolean finishedItem = !input.catalyst().isEmpty()
                    && ItemStack.isSameItemSameComponents(input.catalyst(), recipe.resultItem());
            if (!catalyst && !finishedItem && !input.catalyst().isEmpty()) {
                continue;
            }
            boolean exact = recipe.matches(input, level);
            var candidate = InfusionPreparation.Candidate.of(recipe, input, exact, catalyst);
            if (exact) {
                best = candidate;
                break;
            }
            if (input.catalyst().isEmpty() && candidate.differences() >= recipe.components().size() + input.components().size()) {
                continue;
            }
            if (best == null || (catalyst && !best.catalyst())
                    || (catalyst == best.catalyst() && candidate.differences() < best.differences())) {
                best = candidate;
            }
        }
        if (best == null) {
            return new InfusionPreparation(ItemStack.EMPTY, AspectList.EMPTY, 0, false, InfusionPreparation.IngredientIcon.EMPTY,
                    List.of(input.catalyst().isEmpty() ? InfusionPreparation.line("missing_catalyst", false)
                            : net.minecraft.network.chat.Component.translatable("thaumicenergistics_ce.monitor.bubble.no_recipe")
                                    .withStyle(net.minecraft.ChatFormatting.GOLD)), List.of());
        }
        var recipe = best.recipe();
        ItemStack result = best.catalyst() ? recipe.assemble(input) : recipe.resultItem();
        return best.preview(result, access.tece$projectedCost(level, recipe.aspects()));
    }

    public static boolean hasFixedOutput(InfusionRecipe recipe, net.minecraft.core.HolderLookup.Provider registries) {
        return InfusionRecipe.MAP_CODEC.codec()
                .encodeStart(registries.createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE), recipe)
                .result()
                .filter(json -> json.isJsonObject() && json.getAsJsonObject().has("result"))
                .isPresent();
    }
}
