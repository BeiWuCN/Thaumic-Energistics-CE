package com.beiwu.thaumicenergistics_ce.integration.jei;
import com.beiwu.thaumicenergistics_ce.registry.TECEItems;

import com.leclowndu93150.thaumaturge.compat.jei.category.CrucibleCategory;
import com.leclowndu93150.thaumaturge.compat.jei.category.InfusionCategory;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.world.item.crafting.RecipeHolder;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import net.minecraft.resources.ResourceLocation;
import com.beiwu.thaumicenergistics_ce.ThEIds;
import com.beiwu.thaumicenergistics_ce.util.ThELog;

/**
 * Thaumic Energistics 的 JEI 插件，配方转移那一半，两侧 JEI 都会向它索取。
 * 这里不写任何界面类，专用服务端也要跑它。
 * 幽灵原料处理器在另一个插件 [client.jei.ThEJeiClientPlugin] 里，有自己的 UID。
 */
@JeiPlugin
public class ThEJeiPlugin implements IModPlugin {

    private static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath(ThEIds.MODID, "jei_plugin");

    /**
     * 构造时打一行日志：[ForgePluginFinder] 只报告找到的插件，不报告漏掉的。
     * 没这行就分不清“没加载”和“加载了但沉默”。
     */
    public ThEJeiPlugin() {
        ThELog.LOG.info("JEI plugin constructed ({})", UID);
        // 源质 key 的 JEI 配料转换要登记到 AE2 JEI 整合的注册表；整合缺席时整段跳过，
        // 否则解析到该整合的类型会抛 NoClassDefFoundError。AE2JEI_MOD_ID 是编译期常量，
        // 取它不会触发 Ae2JeiEssentiaBridge 的类加载。
        if (net.neoforged.fml.ModList.get().isLoaded(Ae2JeiEssentiaBridge.AE2JEI_MOD_ID)) {
            Ae2JeiEssentiaBridge.registerIfAbsent();
        }
    }

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new net.minecraft.world.item.ItemStack(TECEItems.ARCANE_CRAFTING_TERMINAL.get()), ArcaneJeiRecipeType.arcane());
        registration.addRecipeCatalyst(new net.minecraft.world.item.ItemStack(TECEItems.WIRELESS_ARCANE_CRAFTING_TERMINAL.get()), ArcaneJeiRecipeType.arcane());
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        // 用自带配方类型的处理器，别只给 [IRecipeTransferInfo]。
        // info 会被 JEI 的 [BasicRecipeTransferHandler] 包起来：它假定槽位一一对应，12 对 9 时就拒绝。
        registration.addRecipeTransferHandler(
                new KnowledgeInscriberRecipeTransfer(registration.getTransferHelper()),
                ArcaneJeiRecipeType.arcane());
        // 还有奥术合成终端的网格，同样来自奥术工作台分类。
        // 没有共用第 1 个处理器：铭刻机的网格是幽灵网格，终端的是真实槽位。
        registration.addRecipeTransferHandler(
                new ArcaneCraftingRecipeTransfer(registration.getTransferHelper()),
                ArcaneJeiRecipeType.arcane());
        registration.addRecipeTransferHandler(
                new CraftingRecipeTransfer(registration.getTransferHelper()), RecipeTypes.CRAFTING);
        // 坩埚配方编成处理样板，不从合成分类走：它要的是源质，不是九个格子。
        // 这条也把坩埚配方从 AE2 的通用处理器手里接过来——通用那条会把要素丢掉。
        for (var category : java.util.List.of(CrucibleCategory.RECIPE_TYPE, InfusionCategory.RECIPE_TYPE)) {
            var type = holderType(category);
            registration.addRecipeTransferHandler(
                    new ThaumaturgeProcessingPatternTransfer(registration.getTransferHelper(), type), type);
        }
        // 一个配方类型一个处理器就能服务有线和无线终端。
        // 分开注册只会让其中一个把另一个替换掉。
    }

    @SuppressWarnings("unchecked")
    private static RecipeType<RecipeHolder<?>> holderType(RecipeType<?> type) {
        return (RecipeType<RecipeHolder<?>>) type;
    }
}
