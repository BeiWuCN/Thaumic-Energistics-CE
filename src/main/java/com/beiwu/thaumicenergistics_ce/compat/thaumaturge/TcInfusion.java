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
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;

/**
 * 注魔祭坛，回答本 mod 对它的四个问题。{@code BlockEntityInfusionMatrix} 就是祭坛，
 * 数值经 {@link Altar} 传出；{@code InfusionStabilitySurvey} 知道哪些方块破坏对称性；
 * 催化剂立在矩阵下两格；配方类型是 {@code TTRecipeTypes.INFUSION}。
 */
public final class TcInfusion {
    public static Class<BlockEntityInfusionMatrix> matrixType() {
        return BlockEntityInfusionMatrix.class;
    }

    private TcInfusion() {}

    /** 基座在矩阵下多少格。 */

    // -- 祭坛 -----------------------------------------------------------

    /** 祭坛的实时数值，在读取处冻结。 */
    public record Altar(boolean crafting, float stability, @Nullable AspectList remaining,
            @Nullable AspectList totalCost, ItemStack result, @Nullable Integer instability) {}

    /** {@code pos} 处的祭坛，该方块不是祭坛则为 null。 */
    public static @Nullable Altar altarAt(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof BlockEntityInfusionMatrix matrix) {
            var job = ((InfusionMatrixJobAccessor) (Object) matrix).tece$getJob();
            return new Altar(matrix.isCrafting(), matrix.stability(), matrix.remainingEssentia(),
                    job == null ? null : job.cost(),
                    job == null ? ItemStack.EMPTY : job.result().copy(),
                    job == null ? null : job.instability());
        }
        return null;
    }

    /** 破坏祭坛对称性的方块，勘测无答案则为 null。勘测扫一个立方体，故调用方会缓存；
     * 副本在这里复制，调用方要跨 tick 拿着它。 */
    public static @Nullable List<BlockPos> problemBlocks(Level level, BlockPos matrix) {
        InfusionStabilitySurvey.Result survey = InfusionStabilitySurvey.survey(level, matrix);
        return survey == null ? null : List.copyOf(survey.problemBlocks());
    }

    // -- 催化剂 --------------------------------------------------------


    // -- 配方 ----------------------------------------------------------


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
        for (var holder : level.getRecipeManager().getAllRecipesFor(TTRecipeTypes.INFUSION.get())) {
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
        ItemStack result = best.catalyst() ? recipe.assemble(input, level.registryAccess()) : recipe.resultItem();
        return best.preview(result, access.tece$projectedCost(level, recipe.aspects()));
    }
}
