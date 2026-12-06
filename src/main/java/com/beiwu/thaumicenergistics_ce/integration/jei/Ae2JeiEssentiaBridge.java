package com.beiwu.thaumicenergistics_ce.integration.jei;

import com.beiwu.thaumicenergistics_ce.util.ThELog;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.compat.jei.ingredient.AspectIngredientType;
import tamaized.ae2jeiintegration.api.integrations.jei.IngredientConverter;
import tamaized.ae2jeiintegration.api.integrations.jei.IngredientConverters;

/**
 * 把源质转换器塞进 AE2 JEI 整合的注册表。
 *
 * <p>单独一个类是有意的：{@code ae2jeiintegration} 是可选运行期 mod，常规类里直接引用它的类型，
 * 没装时会在加载阶段抛 {@code NoClassDefFoundError}。调用点先用 loaded-mod 检查挡住，
 * JVM 就不会解析到这个类。</p>
 *
 * <p>按配料类型去重：整合若已带同类型转换器，这里跳过，不重复注册也不抛错。</p>
 */
public final class Ae2JeiEssentiaBridge {

    public static final String AE2JEI_MOD_ID = "ae2jeiintegration";

    private Ae2JeiEssentiaBridge() {
    }

    public static void registerIfAbsent() {
        IngredientConverter<AspectInstance> existing =
                IngredientConverters.getConverter(AspectIngredientType.INSTANCE);
        if (existing != null) {
            ThELog.LOG.debug("AE2 JEI 整合已有源质转换器，跳过兜底注册。");
            return;
        }
        if (IngredientConverters.register(EssentiaKeyJeiConverter.INSTANCE)) {
            ThELog.LOG.info("已注册源质 key 到 JEI 要素配料的转换器。");
        } else {
            ThELog.LOG.debug("源质转换器已存在（并发注册），本次跳过。");
        }
    }
}
