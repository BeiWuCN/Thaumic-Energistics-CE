package com.beiwu.thaumicenergisticsce.mixin;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Select optional targets before Mixin resolves their classes. */
public final class OptionalIntegrationPlugin implements IMixinConfigPlugin {
    @Override
    public List<String> getMixins() {
        var loaded = LoadingModList.get();
        List<String> mixins = new ArrayList<>();
        if (loaded.getModFileById("advanced_ae") != null) {
            mixins.add("AdvancedProviderEssentiaMixin");
            mixins.add("AdvancedIOBusEssentiaMixin");
            mixins.add("AdvancedStockBusEssentiaMixin");
            mixins.add("AdvancedProviderMenuEssentiaMixin");
        }
        if (loaded.getModFileById("ae2lt") != null) {
            mixins.add("LightningProviderEssentiaMixin");
            mixins.add("PigmeeProviderEssentiaMixin");
            mixins.add("PigmeeProviderMenuEssentiaMixin");
        }
        return mixins;
    }

    @Override public void onLoad(String pkg) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override
    public boolean shouldApplyMixin(String target, String mixin) {
        return !mixin.endsWith(".ArcaneJeiCrystalMixin")
                || LoadingModList.get().getModFileById("jei") != null;
    }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) {}
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
